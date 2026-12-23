import { describe, it, expect, vi } from 'vitest'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import UrlList from '../src/components/UrlList'

const longUrl = 'https://example.com/very/long/path/that/exceeds/thirty/characters'
const truncatedLongUrl = `${longUrl.slice(0, 30)}…`
const mockUrls = [
  {
    shortCode: 'abc123',
    originalUrl: longUrl,
    clickCount: 12,
    createdAt: '2025-01-01T12:00:00Z',
  },
  {
    shortCode: 'myalias',
    originalUrl: 'https://example.org',
    clickCount: 1,
    createdAt: '2025-01-02T12:00:00Z',
  },
]

describe('UrlList', () => {
  it('renders the heading, count and mock URL data', () => {
    render(<UrlList urls={mockUrls} onDelete={vi.fn()} />)

    expect(screen.getByRole('heading', { name: 'Shortened URLs' })).toBeInTheDocument()
    expect(screen.getByText('2 URLs')).toBeInTheDocument()
    expect(screen.getByText('abc123')).toBeInTheDocument()
    expect(screen.getByText('myalias')).toBeInTheDocument()
    expect(screen.getByText(truncatedLongUrl)).toBeInTheDocument()
    expect(screen.getByTitle(longUrl)).toBeInTheDocument()
    expect(screen.getByText('https://example.org')).toBeInTheDocument()
    expect(screen.getByText('12 clicks')).toBeInTheDocument()
    expect(screen.getByText('1 click')).toBeInTheDocument()
    expect(screen.getAllByRole('listitem')).toHaveLength(2)
  })

  it('renders Visit links that open in a new tab', () => {
    render(<UrlList urls={mockUrls} onDelete={vi.fn()} />)

    const visitLinks = screen.getAllByRole('link', { name: 'Visit' })
    expect(visitLinks).toHaveLength(2)
    expect(visitLinks[0]).toHaveAttribute('href', '/abc123')
    expect(visitLinks[0]).toHaveAttribute('target', '_blank')
    expect(visitLinks[0]).toHaveAttribute('rel', 'noopener noreferrer')
    expect(visitLinks[1]).toHaveAttribute('href', '/myalias')
  })

  it('calls onDelete with the selected item when Remove is clicked', async () => {
    const onDelete = vi.fn()
    const user = userEvent.setup()
    render(<UrlList urls={mockUrls} onDelete={onDelete} />)

    const firstCard = screen.getByText('abc123').closest('li')
    await user.click(within(firstCard).getByRole('button', { name: 'Remove' }))

    expect(onDelete).toHaveBeenCalledTimes(1)
    expect(onDelete).toHaveBeenCalledWith(mockUrls[0])
  })

  it('disables the Remove button for the item currently being deleted', () => {
    render(<UrlList urls={mockUrls} onDelete={vi.fn()} deletingCode="abc123" />)

    const firstCard = screen.getByText('abc123').closest('li')
    expect(within(firstCard).getByRole('button', { name: 'Removing...' })).toBeDisabled()
    const secondCard = screen.getByText('myalias').closest('li')
    expect(within(secondCard).getByRole('button', { name: 'Remove' })).toBeEnabled()
  })

  it('shows the empty state when there are no URLs', () => {
    render(<UrlList urls={[]} onDelete={vi.fn()} />)

    expect(screen.getByText('0 URLs')).toBeInTheDocument()
    expect(screen.getByText('No URLs yet')).toBeInTheDocument()
    expect(screen.getByText('Shorten your first link using the form above.')).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Visit' })).not.toBeInTheDocument()
  })

  it('mounts without crashing when urls is not provided', () => {
    render(<UrlList />)

    expect(screen.getByText('No URLs yet')).toBeInTheDocument()
  })
})
