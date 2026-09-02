import { Button } from '@/components/ui/button'

function App() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center gap-4 bg-background text-foreground">
      <h1 className="text-2xl font-semibold">NexERP</h1>
      <p className="text-muted-foreground">Frontend scaffold is up and running.</p>
      <Button>Get started</Button>
    </div>
  )
}

export default App
