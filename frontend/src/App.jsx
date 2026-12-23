import { useCallback, useEffect, useState } from 'react'
import ShortenForm from './components/ShortenForm'
import UrlList from './components/UrlList'
import { getAllShortened } from './api'

export default function App() {
  const [shortened, setShortened] = useState(null)
  const [urls, setUrls] = useState([])
  const [listError, setListError] = useState(null)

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

  return (
    <main className="flex min-h-screen items-start justify-center bg-slate-100 p-6">
      <section className="w-full max-w-3xl rounded-2xl bg-white p-8 shadow-lg">
        <h1 className="mb-2 text-2xl font-bold text-slate-900">URL Shortener</h1>
        <p className="mb-6 text-sm text-slate-500">Shorten a long link in one step.</p>
        <ShortenForm onShortened={handleShortened} />
        {shortened && (
          <div className="mt-4 rounded-lg bg-emerald-50 p-3 text-sm text-emerald-800">
            <p className="font-medium">Short URL: {shortened.shortUrl}</p>
            <a
              href={shortened.shortUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="mt-1 inline-block break-all font-semibold text-indigo-600 underline hover:text-indigo-800"
            >
              {shortened.shortUrl}
            </a>
          </div>
        )}
        {listError && (
          <p role="alert" className="mt-4 rounded-lg bg-rose-50 p-3 text-sm text-rose-700">
            {listError}
          </p>
        )}
        <UrlList urls={urls} />
      </section>
    </main>
  )
}
