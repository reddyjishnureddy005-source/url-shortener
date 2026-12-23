import { useState } from 'react'
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import ShortenForm from '../src/components/ShortenForm'
import { shortenUrl } from '../src/api'

vi.mock('../src/api', () => ({
  shortenUrl: vi.fn(),
}))

function Harness() {
  const [shortened, setShortened] = useState(null)
  return (
    <>
      <ShortenForm onShortened={setShortened} />
      {shortened && <p>Short URL: {shortened.shortUrl}</p>}
    </>
  )
}

describe('ShortenForm', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders the URL input, alias input and submit button', () => {
    render(<ShortenForm onShortened={vi.fn()} />)

    expect(screen.getByLabelText('Long URL')).toBeInTheDocument()
    expect(screen.getByLabelText('Custom alias (optional)')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Shorten' })).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('posts the URL and alias and shows the success result', async () => {
    shortenUrl.mockResolvedValue({
      shortUrl: 'http://localhost:8080/myalias',
      shortCode: 'myalias',
      createdAt: '2025-01-01T12:00:00Z',
    })
    const user = userEvent.setup()
    render(<Harness />)

    await user.type(screen.getByLabelText('Long URL'), 'https://example.com/very/long/path')
    await user.type(screen.getByLabelText('Custom alias (optional)'), 'myalias')
    await user.click(screen.getByRole('button', { name: 'Shorten' }))

    expect(await screen.findByText('Short URL: http://localhost:8080/myalias')).toBeInTheDocument()
    expect(shortenUrl).toHaveBeenCalledWith('https://example.com/very/long/path', 'myalias')
    expect(screen.getByLabelText('Long URL')).toHaveValue('')
    expect(screen.getByLabelText('Custom alias (optional)')).toHaveValue('')
  })

  it('omits the alias when it is blank and calls onShortened', async () => {
    shortenUrl.mockResolvedValue({
      shortUrl: 'http://localhost:8080/abc123',
      shortCode: 'abc123',
      createdAt: '2025-01-01T12:00:00Z',
    })
    const onShortened = vi.fn()
    const user = userEvent.setup()
    render(<ShortenForm onShortened={onShortened} />)

    await user.type(screen.getByLabelText('Long URL'), 'https://example.com')
    await user.click(screen.getByRole('button', { name: 'Shorten' }))

    expect(shortenUrl).toHaveBeenCalledWith('https://example.com', undefined)
    expect(onShortened).toHaveBeenCalledWith({
      shortUrl: 'http://localhost:8080/abc123',
      shortCode: 'abc123',
      createdAt: '2025-01-01T12:00:00Z',
    })
  })

  it('displays the inline error message returned by the backend', async () => {
    shortenUrl.mockRejectedValue({
      response: { data: { message: "The alias 'myalias' is already taken." } },
    })
    const onShortened = vi.fn()
    const user = userEvent.setup()
    render(<ShortenForm onShortened={onShortened} />)

    await user.type(screen.getByLabelText('Long URL'), 'https://example.com')
    await user.type(screen.getByLabelText('Custom alias (optional)'), 'myalias')
    await user.click(screen.getByRole('button', { name: 'Shorten' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(
      "The alias 'myalias' is already taken.",
    )
    expect(onShortened).not.toHaveBeenCalled()
  })

  it('shows a client-side error for URLs with an unsupported scheme', async () => {
    const user = userEvent.setup()
    render(<ShortenForm onShortened={vi.fn()} />)

    await user.type(screen.getByLabelText('Long URL'), 'javascript:alert(1)')
    await user.click(screen.getByRole('button', { name: 'Shorten' }))

    expect(screen.getByRole('alert')).toHaveTextContent(
      'URL must start with http:// or https://',
    )
    expect(shortenUrl).not.toHaveBeenCalled()
  })

  it('shows a loading state while the request is in flight', async () => {
    let resolveRequest
    shortenUrl.mockReturnValue(new Promise((resolve) => {
      resolveRequest = resolve
    }))
    const user = userEvent.setup()
    render(<ShortenForm onShortened={vi.fn()} />)

    await user.type(screen.getByLabelText('Long URL'), 'https://example.com')
    await user.click(screen.getByRole('button', { name: 'Shorten' }))

    const loadingButton = screen.getByRole('button', { name: 'Shortening...' })
    expect(loadingButton).toBeDisabled()

    resolveRequest({
      shortUrl: 'http://localhost:8080/abc123',
      shortCode: 'abc123',
      createdAt: '2025-01-01T12:00:00Z',
    })

    expect(await screen.findByRole('button', { name: 'Shorten' })).toBeEnabled()
  })
})
