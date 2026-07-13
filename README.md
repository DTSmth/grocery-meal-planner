# Grocery Meal Planner

A household meal planning app: build a library of meals, plan your week, and get an automatically deduplicated shopping list.

## Stack

- **Frontend**: React 18 + Vite + Tailwind CSS
- **Backend**: Java 21 + Spring Boot 3.4.1
- **Database**: PostgreSQL 16
- **AI**: Claude (via Anthropic API) for recipe URL parsing

## Prerequisites

- Java 21
- Node.js 18+ (or Bun)
- Docker (for PostgreSQL)
- Maven 3.9+
- An [Anthropic API key](https://console.anthropic.com/)

## Quick Start

### 1. Start the database

```bash
cd grocery-meal-planner
docker-compose up -d
```

### 2. Configure environment

```bash
cp .env.example .env
# Edit .env and set your ANTHROPIC_API_KEY
```

The backend reads env vars from the shell. Export them before running:

```bash
export $(cat .env | xargs)
```

### 3. Start the backend

```bash
cd backend
./mvnw spring-boot:run
```

The API runs at `http://localhost:8080`.

### 4. Start the frontend

```bash
cd frontend
npm install
npm run dev
```

The app runs at `http://localhost:5173`.

## Features

- **Meal Library**: Create meals manually or import from a recipe URL (AI-powered)
- **Weekly Planner**: Drag meals onto days, adjust serving sizes
- **Shopping List**: Automatically aggregated and deduplicated across all planned meals
- **Pantry**: Track what you have; pantry items are subtracted from your shopping list
- **Suggestions**: "What can I make?" — ranked by pantry coverage
- **Households**: Share your meal plan with family members via invite link

## Environment Variables

| Variable | Description | Default |
|---|---|---|
| `DATABASE_URL` | JDBC URL | `jdbc:postgresql://localhost:5432/groceryplanner` |
| `DATABASE_USER` | DB username | `grocery` |
| `DATABASE_PASSWORD` | DB password | `grocery` |
| `JWT_SECRET` | JWT signing secret (min 32 chars) | — |
| `JWT_EXPIRATION_MS` | Token lifetime in ms | `86400000` (24h) |
| `ANTHROPIC_API_KEY` | Anthropic API key | — |
