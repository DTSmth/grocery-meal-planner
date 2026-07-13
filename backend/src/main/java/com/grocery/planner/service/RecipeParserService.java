package com.grocery.planner.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grocery.planner.exception.RecipeParseException;
import com.grocery.planner.service.IngredientNormalizerService.NormalizedIngredient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Fetches a recipe URL and extracts ingredients.
 *
 * Strategy:
 *   1. Fetch HTML with a browser-like User-Agent
 *   2. Look for schema.org/Recipe in JSON-LD (fast, free, no AI cost)
 *   3. If not found → fall back to AI parsing via IngredientNormalizerService
 *
 * On failure (paywall, timeout, bot block):
 *   → throws RecipeParseException with a user-facing message
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RecipeParserService {

    private final IngredientNormalizerService normalizer;
    private final ObjectMapper objectMapper;

    private static final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public record ParsedRecipe(String name, List<NormalizedIngredient> ingredients) {}

    public ParsedRecipe parseUrl(String url) {
        validateUrl(url);
        String html = fetchHtml(url);

        // Try schema.org/Recipe first (fast, no AI cost)
        var schemaResult = trySchemaOrg(html, url);
        if (schemaResult != null) {
            log.info("recipe.url.import source=schema_org url={} ingredients={}", url,
                    schemaResult.ingredients().size());
            return schemaResult;
        }

        // Fall back to AI
        log.info("recipe.url.import source=claude url={}", url);
        return parseWithClaude(html, url);
    }

    private void validateUrl(String url) {
        try {
            URI uri = URI.create(url);
            if (!"https".equals(uri.getScheme()) && !"http".equals(uri.getScheme())) {
                throw new IllegalArgumentException("Only HTTP/HTTPS URLs are supported");
            }
            String host = uri.getHost();
            if (host == null) throw new IllegalArgumentException("Invalid URL");
            // Block private IP ranges (SSRF protection)
            if (host.equals("localhost") || host.startsWith("127.") ||
                    host.startsWith("192.168.") || host.startsWith("10.") ||
                    host.startsWith("172.16.")) {
                throw new IllegalArgumentException("URL not allowed");
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid URL: " + url);
        }
    }

    private String fetchHtml(String url) {
        try {
            var request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "Mozilla/5.0 (compatible; GroceryPlanner/1.0)")
                    .header("Accept", "text/html,application/xhtml+xml")
                    .GET()
                    .build();

            var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 403 || response.statusCode() == 401) {
                throw new RecipeParseException("This recipe requires a subscription — enter ingredients manually");
            }
            if (response.statusCode() >= 400) {
                throw new RecipeParseException("Couldn't access that URL (HTTP " + response.statusCode() + ")");
            }
            return response.body();
        } catch (RecipeParseException e) {
            throw e;
        } catch (IOException e) {
            throw new RecipeParseException("Couldn't reach that URL — check the address and try again", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RecipeParseException("Request timed out — try again", e);
        }
    }

    private ParsedRecipe trySchemaOrg(String html, String url) {
        try {
            Document doc = Jsoup.parse(html, url);
            for (var script : doc.select("script[type=application/ld+json]")) {
                JsonNode node = objectMapper.readTree(script.html());

                // Handle both direct Recipe and @graph arrays
                JsonNode recipeNode = findRecipeNode(node);
                if (recipeNode == null) continue;

                String name = recipeNode.path("name").asText(null);
                JsonNode ingredientsNode = recipeNode.path("recipeIngredient");
                if (!ingredientsNode.isArray() || ingredientsNode.isEmpty()) continue;

                List<String> rawIngredients = new ArrayList<>();
                for (JsonNode ing : ingredientsNode) {
                    rawIngredients.add(ing.asText());
                }

                List<NormalizedIngredient> normalized = normalizer.normalize(rawIngredients);
                return new ParsedRecipe(name != null ? name : "Imported Recipe", normalized);
            }
        } catch (Exception e) {
            log.debug("schema.org parsing failed (will try Claude): {}", e.getMessage());
        }
        return null;
    }

    private JsonNode findRecipeNode(JsonNode node) {
        if (node.path("@type").asText("").contains("Recipe")) return node;
        if (node.has("@graph")) {
            for (JsonNode item : node.get("@graph")) {
                if (item.path("@type").asText("").contains("Recipe")) return item;
            }
        }
        return null;
    }

    private ParsedRecipe parseWithClaude(String html, String url) {
        // Extract visible text from HTML to avoid sending massive HTML to Claude
        Document doc = Jsoup.parse(html, url);
        // Remove scripts and styles
        doc.select("script, style, nav, footer, header, aside").remove();
        String text = doc.body().text();

        // Limit to first 4000 chars to stay within token budget
        if (text.length() > 4000) text = text.substring(0, 4000);

        String title = doc.title();
        List<NormalizedIngredient> ingredients = normalizer.normalize(List.of(text));
        return new ParsedRecipe(title.isBlank() ? "Imported Recipe" : title, ingredients);
    }
}
