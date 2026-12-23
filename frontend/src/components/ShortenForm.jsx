import { useState } from 'react'
import { shortenUrl } from '../api'

export default function ShortenForm({ onShortened }) {
  const [url, setUrl] = useState('')
  const [alias, setAlias] = useState('')
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(false)

  async function handleSubmit(e) {
    e.preventDefault()
    setError(null)

    const trimmedUrl = url.trim()
    if (!trimmedUrl.startsWith('http://') && !trimmedUrl.startsWith('https://')) {
      setError('URL must start with http:// or https://')
      return
    }

    setLoading(true)
    try {
      const data = await shortenUrl(trimmedUrl, alias.trim() || undefined)
      onShortened(data)
      setUrl('')
      setAlias('')
    } catch (err) {
      setError(err.response?.data?.message || err.message || 'Request failed')
    } finally {
      setLoading(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4" noValidate>
      <div>
        <label htmlFor="originalUrl" className="mb-1 block text-sm font-medium text-slate-700">
          Long URL
        </label>
        <input
          id="originalUrl"
          name="originalUrl"
          type="text"
          value={url}
          onChange={(e) => setUrl(e.target.value)}
          placeholder="https://example.com/very/long/path"
          className="w-full rounded-lg border border-slate-300 px-4 py-2 text-slate-800 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
        />
      </div>
      <div>
        <label htmlFor="customAlias" className="mb-1 block text-sm font-medium text-slate-700">
          Custom alias (optional)
        </label>
        <input
          id="customAlias"
          name="customAlias"
          type="text"
          value={alias}
          onChange={(e) => setAlias(e.target.value)}
          placeholder="myalias"
          className="w-full rounded-lg border border-slate-300 px-4 py-2 text-slate-800 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
        />
      </div>
      <button
        type="submit"
        disabled={loading}
        className="w-full rounded-lg bg-indigo-600 px-4 py-2 font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-60"
      >
        {loading ? 'Shortening...' : 'Shorten'}
      </button>
      {error && (
        <p role="alert" className="rounded-lg bg-rose-50 p-3 text-sm text-rose-700">
          {error}
        </p>
      )}
    </form>
  )
}
