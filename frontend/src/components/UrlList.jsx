function truncateUrl(url, maxLength = 30) {
  if (!url) return ''
  return url.length > maxLength ? `${url.slice(0, maxLength)}…` : url
}

function formatClicks(count) {
  const n = Number(count) || 0
  return `${n} ${n === 1 ? 'click' : 'clicks'}`
}

export default function UrlList({ urls, onDelete, deletingCode }) {
  const items = Array.isArray(urls) ? urls : []

  return (
    <section className="w-full">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-lg font-semibold text-slate-900 sm:text-xl">Shortened URLs</h2>
        <span className="rounded-full border border-slate-200 bg-white px-3 py-1 text-xs font-medium text-slate-600 shadow-sm">
          {items.length} {items.length === 1 ? 'URL' : 'URLs'}
        </span>
      </div>

      {items.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white/70 p-8 text-center shadow-sm">
          <p className="text-sm font-medium text-slate-600">No URLs yet</p>
          <p className="mt-1 text-xs text-slate-400">Shorten your first link using the form above.</p>
        </div>
      ) : (
        <ul className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {items.map((item) => (
            <li
              key={item.shortCode}
              className="flex flex-col justify-between rounded-xl border border-slate-200 bg-white p-4 shadow-sm transition duration-200 hover:-translate-y-0.5 hover:border-brand-200 hover:shadow-md"
            >
              <div className="space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <span
                    className="truncate font-mono text-sm font-semibold text-brand-700"
                    title={item.shortCode}
                  >
                    {item.shortCode}
                  </span>
                  <span className="shrink-0 rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-600">
                    {formatClicks(item.clickCount)}
                  </span>
                </div>
                <p
                  className="break-all text-sm leading-relaxed text-slate-600"
                  title={item.originalUrl}
                >
                  {truncateUrl(item.originalUrl)}
                </p>
              </div>
              <div className="mt-4 flex items-center gap-2">
                <a
                  href={`/${item.shortCode}`}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex flex-1 items-center justify-center rounded-lg bg-brand-600 px-3 py-2 text-xs font-semibold text-white shadow-sm transition hover:bg-brand-700 hover:shadow-md focus:outline-none focus:ring-2 focus:ring-brand-500 focus:ring-offset-2"
                >
                  Visit
                </a>
                <button
                  type="button"
                  onClick={() => onDelete?.(item)}
                  disabled={deletingCode === item.shortCode}
                  className="rounded-lg border border-rose-200 bg-white px-3 py-2 text-xs font-semibold text-rose-600 transition hover:border-rose-300 hover:bg-rose-50 focus:outline-none focus:ring-2 focus:ring-rose-200 disabled:cursor-not-allowed disabled:opacity-60"
                >
                  {deletingCode === item.shortCode ? 'Removing...' : 'Remove'}
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
