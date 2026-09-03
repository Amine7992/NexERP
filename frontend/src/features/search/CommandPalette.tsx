import { useEffect, useRef, useState, type KeyboardEvent } from 'react'
import { createPortal } from 'react-dom'
import { useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { Search } from 'lucide-react'
import { cn } from '@/lib/utils'
import { useAuthStore } from '@/stores/auth-store'
import { useCommandPaletteStore } from '@/stores/command-palette-store'
import { search } from './api'
import type { SearchResultResponse } from './types'

const FOCUSABLE_SELECTOR = 'input, button:not([disabled]), [tabindex]:not([tabindex="-1"])'

const typeLabels: Record<string, string> = {
  PRODUCT: 'Product',
  CUSTOMER: 'Customer',
  SUPPLIER: 'Supplier',
  SALES_ORDER: 'Sales order',
  PURCHASE_ORDER: 'Purchase order',
  PRODUCTION_ORDER: 'Production order',
  INVOICE: 'Invoice',
  EMPLOYEE: 'Employee',
}

/**
 * Cmd/Ctrl+K global search - mounted once in AppShell so the shortcut works
 * from anywhere in the authenticated app. Backed by the real /api/v1/search
 * endpoint, which already enforces per-category view permissions server
 * side, so this never needs its own permission gating.
 */
export function CommandPalette() {
  const open = useCommandPaletteStore((state) => state.open)
  const setOpen = useCommandPaletteStore((state) => state.setOpen)
  const toggle = useCommandPaletteStore((state) => state.toggle)
  const [query, setQuery] = useState('')
  const [activeIndex, setActiveIndex] = useState(0)
  const [wasOpen, setWasOpen] = useState(false)
  const inputRef = useRef<HTMLInputElement>(null)
  const panelRef = useRef<HTMLDivElement>(null)
  const previouslyFocused = useRef<HTMLElement | null>(null)
  const navigate = useNavigate()
  const status = useAuthStore((state) => state.status)

  useEffect(() => {
    if (status !== 'authenticated') return undefined
    const onKeyDown = (event: globalThis.KeyboardEvent) => {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        toggle()
      } else if (event.key === 'Escape') {
        setOpen(false)
      }
    }
    document.addEventListener('keydown', onKeyDown)
    return () => document.removeEventListener('keydown', onKeyDown)
  }, [status, toggle, setOpen])

  // Reset query/activeIndex when the palette transitions to open - adjusting
  // state during render (React's recommended alternative to a "set state in
  // an effect" reset) rather than an Effect.
  if (open && !wasOpen) {
    setWasOpen(true)
    setQuery('')
    setActiveIndex(0)
  } else if (!open && wasOpen) {
    setWasOpen(false)
  }

  // Focus management is an imperative DOM concern, so it stays in an Effect:
  // remember what had focus, move focus in, trap Tab/Shift+Tab inside the
  // palette, and restore focus on close - the same contract the shared
  // Dialog component provides, reimplemented here since this overlay isn't
  // built on Dialog.
  useEffect(() => {
    if (!open) return
    previouslyFocused.current = document.activeElement as HTMLElement | null
    requestAnimationFrame(() => inputRef.current?.focus())

    const onTab = (event: globalThis.KeyboardEvent) => {
      if (event.key !== 'Tab') return
      const items = Array.from(panelRef.current?.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR) ?? [])
      if (items.length === 0) return
      const first = items[0]
      const last = items[items.length - 1]
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault()
        last.focus()
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault()
        first.focus()
      }
    }
    document.addEventListener('keydown', onTab)
    return () => {
      document.removeEventListener('keydown', onTab)
      previouslyFocused.current?.focus()
    }
  }, [open])

  const { data: results, isFetching } = useQuery({
    queryKey: ['search', query],
    queryFn: () => search(query),
    enabled: open && query.trim().length >= 2,
  })
  const items = results ?? []

  const go = (item: SearchResultResponse) => {
    setOpen(false)
    navigate(item.url)
  }

  const onInputKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'ArrowDown') {
      event.preventDefault()
      setActiveIndex((i) => Math.min(i + 1, Math.max(items.length - 1, 0)))
    } else if (event.key === 'ArrowUp') {
      event.preventDefault()
      setActiveIndex((i) => Math.max(i - 1, 0))
    } else if (event.key === 'Enter' && items[activeIndex]) {
      go(items[activeIndex])
    }
  }

  if (!open) return null

  return createPortal(
    <div className="fixed inset-0 z-[60] flex items-start justify-center pt-24">
      <div className="fixed inset-0 bg-black/50" onClick={() => setOpen(false)} aria-hidden="true" />
      <div
        ref={panelRef}
        role="dialog"
        aria-modal="true"
        aria-label="Search"
        className="relative z-10 w-full max-w-lg overflow-hidden rounded-xl border border-border bg-popover text-popover-foreground shadow-2xl"
      >
        <div className="flex items-center gap-2 border-b border-border px-3">
          <Search className="size-4 text-muted-foreground" />
          <input
            ref={inputRef}
            value={query}
            onChange={(event) => {
              setQuery(event.target.value)
              setActiveIndex(0)
            }}
            onKeyDown={onInputKeyDown}
            placeholder="Search products, orders, customers…"
            className="h-12 flex-1 bg-transparent text-sm outline-none placeholder:text-muted-foreground"
          />
        </div>
        <div className="max-h-96 overflow-y-auto py-1">
          {query.trim().length < 2 ? (
            <p className="px-3 py-6 text-center text-sm text-muted-foreground">Type at least 2 characters to search.</p>
          ) : isFetching ? (
            <p className="px-3 py-6 text-center text-sm text-muted-foreground">Searching…</p>
          ) : items.length === 0 ? (
            <p className="px-3 py-6 text-center text-sm text-muted-foreground">No results.</p>
          ) : (
            items.map((item, index) => (
              <button
                key={`${item.type}-${item.id}`}
                type="button"
                onClick={() => go(item)}
                onMouseEnter={() => setActiveIndex(index)}
                className={cn(
                  'flex w-full items-center justify-between gap-3 px-3 py-2 text-left text-sm',
                  index === activeIndex && 'bg-accent text-accent-foreground',
                )}
              >
                <span className="flex flex-col truncate">
                  <span className="truncate font-medium">{item.label}</span>
                  <span className="truncate text-xs text-muted-foreground">{item.sublabel}</span>
                </span>
                <span className="shrink-0 text-xs text-muted-foreground">{typeLabels[item.type] ?? item.type}</span>
              </button>
            ))
          )}
        </div>
        <div className="border-t border-border px-3 py-1.5 text-right text-xs text-muted-foreground">
          ↑↓ to navigate · Enter to open · Esc to close
        </div>
      </div>
    </div>,
    document.body,
  )
}
