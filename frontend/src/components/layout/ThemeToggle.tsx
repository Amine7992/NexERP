import { Sun, Moon, MonitorCog } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { useThemeStore, type Theme } from '@/stores/theme-store'

const order: Theme[] = ['light', 'dark', 'system']
const icons: Record<Theme, typeof Sun> = { light: Sun, dark: Moon, system: MonitorCog }
const labels: Record<Theme, string> = { light: 'Light theme', dark: 'Dark theme', system: 'System theme' }

export function ThemeToggle() {
  const theme = useThemeStore((state) => state.theme)
  const setTheme = useThemeStore((state) => state.setTheme)
  const Icon = icons[theme]

  return (
    <Button
      variant="ghost"
      size="icon"
      aria-label={`${labels[theme]} - click to change`}
      title={labels[theme]}
      onClick={() => setTheme(order[(order.indexOf(theme) + 1) % order.length])}
    >
      <Icon className="size-4" />
    </Button>
  )
}
