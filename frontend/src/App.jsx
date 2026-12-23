import { useState } from 'react'
import ShortenForm from './components/ShortenForm'

export default function App() {
  const [shortened, setShortened] = useState(null)

  return (
    <main className="flex min-h-screen items-center justify-center bg-slate-100 p-6">
      <section className="w-full max-w-lg rounded-2xl bg-white p-8 shadow-lg">
        <h1 className="mb-2 text-2xl font-bold text-slate-900">URL Shortener</h1>
        <p className="mb-6 text-sm text-slate-500">Shorten a long link in one step.</p>
        <ShortenForm onShortened={setShortened} />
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
      </section>
    </main>
  )
}
