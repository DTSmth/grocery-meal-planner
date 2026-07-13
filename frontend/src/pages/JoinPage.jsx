import { useState, useEffect } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { Users, AlertTriangle, CheckCircle2 } from 'lucide-react'
import { householdApi } from '../api'
import { useAuth } from '../hooks/useAuth'

export default function JoinPage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token')
  const [status, setStatus] = useState('idle') // idle | loading | success | error
  const [error, setError] = useState('')
  const { isAuthenticated, updateToken } = useAuth()
  const navigate = useNavigate()

  useEffect(() => {
    if (!token) {
      setStatus('error')
      setError('Invalid invite link — no token found.')
    }
  }, [token])

  const accept = async () => {
    setStatus('loading')
    setError('')
    try {
      const { newToken } = await householdApi.acceptInvite(token)
      updateToken(newToken)
      setStatus('success')
      setTimeout(() => navigate('/'), 1500)
    } catch (err) {
      setStatus('error')
      setError(err.response?.data?.message || 'Failed to accept invite. The link may have expired.')
    }
  }

  if (!isAuthenticated) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50 p-4">
        <div className="w-full max-w-sm bg-white rounded-xl shadow-sm border border-gray-200 p-8 text-center">
          <div className="w-12 h-12 bg-brand-50 rounded-full flex items-center justify-center mx-auto mb-4">
            <Users size={22} className="text-brand-600" />
          </div>
          <h1 className="text-xl font-bold text-gray-900 mb-2">Household Invite</h1>
          <p className="text-sm text-gray-500 mb-6">
            You've been invited to join a household. Sign in or create an account first, then you'll be redirected back here.
          </p>
          <div className="space-y-2">
            <a
              href={`/login?redirect=${encodeURIComponent(`/join?token=${token}`)}`}
              className="block w-full py-2 bg-brand-600 text-white rounded-lg text-sm font-medium hover:bg-brand-700 text-center"
            >
              Sign In
            </a>
            <a
              href={`/register?redirect=${encodeURIComponent(`/join?token=${token}`)}`}
              className="block w-full py-2 border border-gray-200 text-gray-700 rounded-lg text-sm font-medium hover:bg-gray-50 text-center"
            >
              Create Account
            </a>
          </div>
        </div>
      </div>
    )
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50 p-4">
      <div className="w-full max-w-sm bg-white rounded-xl shadow-sm border border-gray-200 p-8 text-center">
        {status === 'success' ? (
          <>
            <div className="w-12 h-12 bg-green-50 rounded-full flex items-center justify-center mx-auto mb-4">
              <CheckCircle2 size={22} className="text-green-500" />
            </div>
            <h1 className="text-xl font-bold text-gray-900 mb-2">Joined!</h1>
            <p className="text-sm text-gray-500">Redirecting to your planner…</p>
          </>
        ) : (
          <>
            <div className="w-12 h-12 bg-brand-50 rounded-full flex items-center justify-center mx-auto mb-4">
              <Users size={22} className="text-brand-600" />
            </div>
            <h1 className="text-xl font-bold text-gray-900 mb-2">Household Invite</h1>
            <p className="text-sm text-gray-500 mb-6">
              Accept this invite to join a shared household and sync your meal plan.
            </p>

            {status === 'error' && error && (
              <div className="flex items-center gap-2 p-3 mb-4 bg-red-50 text-red-700 rounded-lg text-sm text-left">
                <AlertTriangle size={14} className="flex-shrink-0" />
                {error}
              </div>
            )}

            <button
              onClick={accept}
              disabled={status === 'loading' || !token}
              className="w-full py-2 bg-brand-600 text-white rounded-lg text-sm font-medium hover:bg-brand-700 disabled:opacity-50 transition-colors"
            >
              {status === 'loading' ? 'Joining…' : 'Accept Invite'}
            </button>
            <button
              onClick={() => navigate('/')}
              className="mt-2 w-full py-2 text-sm text-gray-500 hover:text-gray-700"
            >
              Cancel
            </button>
          </>
        )}
      </div>
    </div>
  )
}
