import { useState } from 'react'
import { X, Save, AlertTriangle } from 'lucide-react'
import { mealsApi } from '../../api'

export default function IngredientReviewModal({ data, onSave, onClose }) {
  const [name, setName] = useState(data.name || '')
  const [ingredients, setIngredients] = useState(data.ingredients || [])
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  const updateIngredient = (index, field, value) => {
    setIngredients(prev => prev.map((ing, i) =>
      i === index ? { ...ing, [field]: value } : ing
    ))
  }

  const removeIngredient = (index) => {
    setIngredients(prev => prev.filter((_, i) => i !== index))
  }

  const handleSave = async () => {
    if (!name.trim()) { setError('Meal name is required'); return }
    if (ingredients.length === 0) { setError('At least one ingredient is required'); return }
    setSaving(true)
    setError('')
    try {
      await mealsApi.create({ name: name.trim(), ingredients })
      onSave()
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to save meal')
      setSaving(false)
    }
  }

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-xl shadow-xl w-full max-w-2xl max-h-[90vh] flex flex-col">
        {/* Header */}
        <div className="flex items-center justify-between p-5 border-b border-gray-100">
          <div>
            <h2 className="font-semibold text-gray-900">Review Parsed Recipe</h2>
            <p className="text-xs text-gray-500 mt-0.5">Verify ingredients before saving to your library</p>
          </div>
          <button onClick={onClose} className="text-gray-400 hover:text-gray-600">
            <X size={20} />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-5 space-y-4">
          {error && (
            <div className="flex items-center gap-2 p-3 bg-red-50 text-red-700 rounded-lg text-sm">
              <AlertTriangle size={14} className="flex-shrink-0" />
              {error}
            </div>
          )}

          {/* Meal name */}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Meal Name</label>
            <input
              type="text"
              value={name}
              onChange={e => setName(e.target.value)}
              className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
            />
          </div>

          {/* Ingredients table */}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">
              Ingredients ({ingredients.length})
            </label>
            <div className="border border-gray-200 rounded-lg overflow-hidden">
              <table className="w-full text-sm">
                <thead>
                  <tr className="bg-gray-50 border-b border-gray-200">
                    <th className="text-left px-3 py-2 text-xs font-semibold text-gray-500">Ingredient</th>
                    <th className="text-left px-3 py-2 text-xs font-semibold text-gray-500 w-20">Qty</th>
                    <th className="text-left px-3 py-2 text-xs font-semibold text-gray-500 w-24">Unit</th>
                    <th className="w-8"></th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {ingredients.map((ing, i) => (
                    <tr key={i} className={ing.flagged ? 'bg-amber-50' : ''}>
                      <td className="px-3 py-1.5">
                        <input
                          type="text"
                          value={ing.canonicalName || ''}
                          onChange={e => updateIngredient(i, 'canonicalName', e.target.value)}
                          className="w-full text-sm border-0 bg-transparent focus:outline-none focus:bg-white focus:ring-1 focus:ring-brand-400 rounded px-1"
                        />
                        {ing.rawText && ing.rawText !== ing.canonicalName && (
                          <p className="text-xs text-gray-400 px-1 truncate">{ing.rawText}</p>
                        )}
                      </td>
                      <td className="px-3 py-1.5">
                        <input
                          type="number"
                          min="0"
                          step="any"
                          value={ing.quantity || ''}
                          onChange={e => updateIngredient(i, 'quantity', e.target.value)}
                          placeholder="—"
                          className="w-full text-sm border-0 bg-transparent focus:outline-none focus:bg-white focus:ring-1 focus:ring-brand-400 rounded px-1"
                        />
                      </td>
                      <td className="px-3 py-1.5">
                        <input
                          type="text"
                          value={ing.unit || ''}
                          onChange={e => updateIngredient(i, 'unit', e.target.value)}
                          placeholder="—"
                          className="w-full text-sm border-0 bg-transparent focus:outline-none focus:bg-white focus:ring-1 focus:ring-brand-400 rounded px-1"
                        />
                      </td>
                      <td className="px-2 py-1.5">
                        <button
                          onClick={() => removeIngredient(i)}
                          className="text-gray-300 hover:text-red-500 transition-colors"
                        >
                          <X size={14} />
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {ingredients.some(i => i.flagged) && (
              <p className="text-xs text-amber-600 mt-1.5 flex items-center gap-1">
                <AlertTriangle size={12} />
                Highlighted rows had parsing uncertainty — please review
              </p>
            )}
          </div>
        </div>

        {/* Footer */}
        <div className="flex items-center justify-end gap-3 p-5 border-t border-gray-100">
          <button onClick={onClose} className="px-4 py-2 text-sm text-gray-600 hover:text-gray-900">
            Cancel
          </button>
          <button
            onClick={handleSave}
            disabled={saving}
            className="flex items-center gap-2 px-4 py-2 bg-brand-600 text-white rounded-lg text-sm font-medium hover:bg-brand-700 disabled:opacity-50 transition-colors"
          >
            <Save size={14} />
            {saving ? 'Saving…' : 'Save to Library'}
          </button>
        </div>
      </div>
    </div>
  )
}
