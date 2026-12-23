import { useCallback, useEffect, useState } from 'react'
import ShortenForm from './components/ShortenForm'
import UrlList from './components/UrlList'
import { deleteShortened, getAllShortened } from './api'

export default function App() {
  const [shortened, setShortened] = useState(null)
  const [urls, setUrls] = useState([])
  const [listError, setListError] = useState(null)
  const [deletingCode, setDeletingCode] = useState(null)

  const loadUrls = useCallback(async () => {
    try {
      const data = await getAllShortened()
      setUrls(Array.isArray(data) ? data : [])
      setListError(null)
    } catch (err) {
      setListError(err.response?.data?.message || err.message || 'Could not load URLs')
    }
  }, [])

  useEffect(() => {
    loadUrls()
  }, [loadUrls])

  async function handleShortened(data) {
    setShortened(data)
    await loadUrls()
  }

  async function handleDelete(item) {
    if (!window.confirm(`Remove the short link "${item.shortCode}"? This cannot be undone.`)) {
      return
    }
    setDeletingCode(item.shortCode)
    setListError(null)
    try {
      await deleteShortened(item.shortCode)
      setUrls((prev) => prev.filter((u) => u.shortCode !== item.shortCode))
      setShortened((prev) => (prev?.shortCode === item.shortCode ? null : prev))
    } catch (err) {
      setListError(err.response?.data?.message || err.message || 'Could not remove URL')
    } finally {
      setDeletingCode(null)
    }
  }

  return (
    <main className="min-h-screen bg-gradient-to-br from-slate-100 via-slate-50 to-brand-100 px-4 py-10 sm:px-6 lg:px-8">
      <div className="mx-auto flex w-full max-w-5xl flex-col gap-8">
        <header className="text-center">
          <h1 className="text-3xl font-bold tracking-tight text-slate-900 sm:text-4xl">
            URL Shortener
          </h1>
          <p className="mx-auto mt-2 max-w-xl text-sm text-slate-500 sm:text-base">
            Shorten a long link in one step.
          </p>
        </header>

        <div className="mx-auto w-full max-w-md">
          <ShortenForm onShortened={handleShortened} />
          {shortened && (
            <div className="mt-4 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800 shadow-sm">
              <p className="font-medium">Short URL: {shortened.shortUrl}</p>
              <a
                href={shortened.shortUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="mt-1 inline-block break-all font-semibold text-brand-600 underline hover:text-brand-800"
              >
                {shortened.shortUrl}
              </a>
            </div>
          )}
        </div>

        {listError && (
          <p
            role="alert"
            className="mx-auto w-full max-w-md rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700"
          >
            {listError}
          </p>
        )}

        <UrlList urls={urls} onDelete={handleDelete} deletingCode={deletingCode} />
      </div>
    </main>
  )
}
