import { useState, useEffect } from 'react'
import { Users, UserPlus, Copy, Check, Crown, X, AlertTriangle } from 'lucide-react'
import { householdApi } from '../api'
import { useAuth } from '../hooks/useAuth'

export default function HouseholdPage() {
  const [household, setHousehold] = useState(null)
  const [members, setMembers] = useState([])
  const [loading, setLoading] = useState(true)
  const [inviteLink, setInviteLink] = useState('')
  const [copied, setCopied] = useState(false)
  const [inviting, setInviting] = useState(false)
  const [error, setError] = useState('')
  const { user } = useAuth()

  const load = async () => {
    setLoading(true)
    try {
      const data = await householdApi.get()
      setHousehold(data)
      setMembers(data.members || [])
    } catch (err) {
      setError('Failed to load household info')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  // Refresh on SSE household events
  useEffect(() => {
    const handler = () => load()
    window.addEventListener('sse:household.updated', handler)
    return () => window.removeEventListener('sse:household.updated', handler)
  }, [])

  const generateInvite = async () => {
    setInviting(true)
    setError('')
    try {
      const { token } = await householdApi.invite()
      setInviteLink(`${window.location.origin}/join?token=${token}`)
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to generate invite link')
    } finally {
      setInviting(false)
    }
  }

  const copyLink = async () => {
    await navigator.clipboard.writeText(inviteLink)
    setCopied(true)
    setTimeout(() => setCopied(false), 2000)
  }

  if (loading) {
    return <div className="p-6 text-center text-gray-400 text-sm">Loading…</div>
  }

  return (
    <div className="p-6 max-w-2xl">
      <div className="mb-6">
        <h2 className="text-xl font-bold text-gray-900">Household</h2>
        {household?.name && (
          <p className="text-sm text-gray-500 mt-0.5">{household.name}</p>
        )}
      </div>

      {error && (
        <div className="flex items-center gap-2 p-3 mb-4 bg-red-50 text-red-700 rounded-lg text-sm">
          <AlertTriangle size={14} className="flex-shrink-0" />
          {error}
        </div>
      )}

      {/* Members */}
      <div className="bg-white border border-gray-200 rounded-xl overflow-hidden mb-6">
        <div className="flex items-center gap-2 px-4 py-3 border-b border-gray-100">
          <Users size={15} className="text-gray-400" />
          <h3 className="font-medium text-gray-900 text-sm">
            Members ({members.length})
          </h3>
        </div>
        {members.length === 0 ? (
          <p className="px-4 py-6 text-sm text-gray-400 text-center">No members found</p>
        ) : (
          <ul className="divide-y divide-gray-100">
            {members.map(member => (
              <li key={member.userId} className="flex items-center justify-between px-4 py-3">
                <div className="flex items-center gap-3">
                  <div className="w-8 h-8 rounded-full bg-brand-100 flex items-center justify-center">
                    <span className="text-xs font-semibold text-brand-700">
                      {(member.displayName || member.email || '?')[0].toUpperCase()}
                    </span>
                  </div>
                  <div>
                    <p className="text-sm font-medium text-gray-900">
                      {member.displayName || member.email}
                      {member.email === user?.email && (
                        <span className="ml-1.5 text-xs text-gray-400">(you)</span>
                      )}
                    </p>
                    {member.displayName && (
                      <p className="text-xs text-gray-400">{member.email}</p>
                    )}
                  </div>
                </div>
                <div className="flex items-center gap-1.5">
                  {member.role === 'OWNER' && (
                    <span className="flex items-center gap-1 text-xs text-amber-600 bg-amber-50 px-2 py-0.5 rounded-full">
                      <Crown size={11} /> Owner
                    </span>
                  )}
                  {member.role === 'MEMBER' && (
                    <span className="text-xs text-gray-400 bg-gray-50 px-2 py-0.5 rounded-full">
                      Member
                    </span>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </div>

      {/* Invite section */}
      <div className="bg-white border border-gray-200 rounded-xl p-4">
        <div className="flex items-center gap-2 mb-3">
          <UserPlus size={15} className="text-gray-400" />
          <h3 className="font-medium text-gray-900 text-sm">Invite someone</h3>
        </div>
        <p className="text-sm text-gray-500 mb-4">
          Generate a single-use invite link. It expires in 48 hours.
        </p>

        {inviteLink ? (
          <div className="space-y-3">
            <div className="flex items-center gap-2 p-3 bg-gray-50 rounded-lg border border-gray-200">
              <p className="text-xs text-gray-600 flex-1 truncate font-mono">{inviteLink}</p>
              <button
                onClick={copyLink}
                className="flex-shrink-0 flex items-center gap-1.5 text-xs font-medium text-brand-600 hover:text-brand-700"
              >
                {copied ? <Check size={13} /> : <Copy size={13} />}
                {copied ? 'Copied!' : 'Copy'}
              </button>
            </div>
            <button
              onClick={() => setInviteLink('')}
              className="text-xs text-gray-400 hover:text-gray-600 flex items-center gap-1"
            >
              <X size={11} /> Clear
            </button>
          </div>
        ) : (
          <button
            onClick={generateInvite}
            disabled={inviting}
            className="flex items-center gap-2 px-4 py-2 bg-brand-600 text-white rounded-lg text-sm font-medium hover:bg-brand-700 disabled:opacity-50 transition-colors"
          >
            <UserPlus size={14} />
            {inviting ? 'Generating…' : 'Generate Invite Link'}
          </button>
        )}
      </div>
    </div>
  )
}
