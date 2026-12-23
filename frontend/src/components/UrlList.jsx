function truncateUrl(url, maxLength = 30) {
  if (!url) return ''
  return url.length > maxLength ? `${url.slice(0, maxLength)}…` : url
}

function formatClicks(count) {
  const n = Number(count) || 0
  return `${n} ${n === 1 ? 'click' : 'clicks'}`
}

export default function UrlList({ urls }) {
  const items = Array.isArray(urls) ? urls : []

  return (
    <div className="mt-8 overflow-x-auto">
      <h2 className="mb-3 text-lg font-semibold text-slate-900">Shortened URLs</h2>
      <table className="w-full border-collapse text-left text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-xs uppercase tracking-wide text-slate-500">
            <th className="py-2 pr-3">Short code</th>
            <th className="py-2 pr-3">Original URL</th>
            <th className="py-2 pr-3">Clicks</th>
            <th className="py-2">Action</th>
          </tr>
        </thead>
        <tbody>
          {items.length === 0 ? (
            <tr>
              <td colSpan={4} className="py-6 text-center text-slate-500">
                No URLs yet
              </td>
            </tr>
          ) : (
            items.map((item) => (
              <tr key={item.shortCode} className="border-b border-slate-100">
                <td className="py-2 pr-3 font-mono text-slate-800">{item.shortCode}</td>
                <td className="py-2 pr-3 text-slate-600" title={item.originalUrl}>
                  {truncateUrl(item.originalUrl)}
                </td>
                <td className="py-2 pr-3 text-slate-700">{formatClicks(item.clickCount)}</td>
                <td className="py-2">
                  <button
                    type="button"
                    onClick={() => {
                      window.location.href = `/${item.shortCode}`
                    }}
                    className="rounded-md bg-indigo-600 px-3 py-1 text-xs font-semibold text-white transition hover:bg-indigo-700"
                  >
                    Visit
                  </button>
                </td>
              </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  )
}
