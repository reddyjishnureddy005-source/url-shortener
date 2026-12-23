import { useState } from 'react'
import { shortenUrl } from './api'

export default function App() {
  const [url, setUrl] = useState('')
  const [alias, setAlias] = useState('')
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)

  async function handleSubmit(e) {
    e.preventDefault()
    setError(null)
    setResult(null)
    try {
      const data = await shortenUrl(url, alias || undefined)
      setResult(data)
    } catch (err) {
      setError(err.response?.data?.message || err.message || 'Request failed')
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center bg-slate-100 p-6">
      <section className="w-full max-w-lg rounded-2xl bg-white p-8 shadow-lg">
        <h1 className="mb-2 text-2xl font-bold text-slate-900">URL Shortener</h1>
        <p className="mb-6 text-sm text-slate-500">Shorten a long link in one step.</p>
        <form onSubmit={handleSubmit} className="space-y-4">
          <input
            type="text"
            value={url}
            onChange={(e) => setUrl(e.target.value)}
            placeholder="https://example.com/very/long/path"
            className="w-full rounded-lg border border-slate-300 px-4 py-2 text-slate-800 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
          />
          <input
            type="text"
            value={alias}
            onChange={(e) => setAlias(e.target.value)}
            placeholder="Custom alias (optional)"
            className="w-full rounded-lg border border-slate-300 px-4 py-2 text-slate-800 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
          />
          <button
            type="submit"
            className="w-full rounded-lg bg-indigo-600 px-4 py-2 font-semibold text-white transition hover:bg-indigo-700"
          >
            Shorten
          </button>
        </form>
        {result && (
          <p className="mt-4 break-all rounded-lg bg-emerald-50 p-3 text-sm text-emerald-700">
            {result.shortUrl}
          </p>
        )}
        {error && (
          <p className="mt-4 rounded-lg bg-rose-50 p-3 text-sm text-rose-700">{error}</p>
        )}
      </section>
    </main>
  )
}
