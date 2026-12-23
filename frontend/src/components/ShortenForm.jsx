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
    <form
      onSubmit={handleSubmit}
      className="mx-auto w-full max-w-md space-y-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-card sm:p-8"
      noValidate
    >
      <div className="space-y-1">
        <label htmlFor="originalUrl" className="block text-sm font-medium text-slate-700">
          Long URL
        </label>
        <input
          id="originalUrl"
          name="originalUrl"
          type="text"
          value={url}
          onChange={(e) => setUrl(e.target.value)}
          placeholder="https://example.com/very/long/path"
          className="w-full rounded-lg border border-slate-300 bg-slate-50 px-4 py-2.5 text-sm text-slate-800 outline-none transition placeholder:text-slate-400 focus:border-brand-500 focus:bg-white focus:ring-2 focus:ring-brand-200"
        />
      </div>
      <div className="space-y-1">
        <label htmlFor="customAlias" className="block text-sm font-medium text-slate-700">
          Custom alias (optional)
        </label>
        <input
          id="customAlias"
          name="customAlias"
          type="text"
          value={alias}
          onChange={(e) => setAlias(e.target.value)}
          placeholder="myalias"
          className="w-full rounded-lg border border-slate-300 bg-slate-50 px-4 py-2.5 text-sm text-slate-800 outline-none transition placeholder:text-slate-400 focus:border-brand-500 focus:bg-white focus:ring-2 focus:ring-brand-200"
        />
      </div>
      <button
        type="submit"
        disabled={loading}
        className="w-full rounded-lg bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700 hover:shadow-md focus:outline-none focus:ring-2 focus:ring-brand-500 focus:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-60"
      >
        {loading ? 'Shortening...' : 'Shorten'}
      </button>
      {error && (
        <p role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </p>
      )}
    </form>
  )
}
