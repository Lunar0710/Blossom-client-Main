import { spawn, ChildProcess } from 'child_process'

/**
 * Full AFK for Bedrock. Nothing can be built into Microsoft's game, so this works from outside: once the
 * player has looked at the game and then left it for ten seconds, its window goes down (a window that is
 * down draws nothing), Windows runs it in its power saving mode and takes back the memory it doesn't need.
 * Opening the window again ends that on the spot.
 */
export const REST_SCRIPT = (pid: number) => `
Add-Type -Namespace Blossom -Name Win -MemberDefinition '
[DllImport("user32.dll")] public static extern IntPtr GetForegroundWindow();
[DllImport("user32.dll")] public static extern uint GetWindowThreadProcessId(IntPtr h, out uint pid);
[DllImport("user32.dll")] public static extern bool IsIconic(IntPtr h);
[DllImport("user32.dll")] public static extern bool ShowWindowAsync(IntPtr h, int how);
[DllImport("psapi.dll")] public static extern bool EmptyWorkingSet(IntPtr p);
[DllImport("kernel32.dll")] public static extern bool SetProcessInformation(IntPtr p, int kind, uint[] state, int size);'
$game = Get-Process -Id ${Math.trunc(pid)}
$seen = $false; $away = 0; $resting = $false; $round = 0
while (-not $game.HasExited) {
  [uint32]$front = 0
  [void][Blossom.Win]::GetWindowThreadProcessId([Blossom.Win]::GetForegroundWindow(), [ref]$front)
  if ($front -eq $game.Id) { $seen = $true; $away = 0 } else { $away++ }
  $rest = $seen -and $away -ge 5
  if ($rest -and -not $resting) {
    $game.Refresh()
    if (-not [Blossom.Win]::IsIconic($game.MainWindowHandle)) { [void][Blossom.Win]::ShowWindowAsync($game.MainWindowHandle, 7) }
  }
  if ($rest -ne $resting) {
    [void][Blossom.Win]::SetProcessInformation($game.Handle, 4, [uint32[]](1, 1, [int]$rest), 12)
    $resting = $rest; $round = 0
    [Console]::Out.WriteLine($(if ($rest) { 'rest' } else { 'awake' }))
  }
  if ($resting) { if ($round % 300 -eq 5) { [void][Blossom.Win]::EmptyWorkingSet($game.Handle) }; $round++ }
  Start-Sleep -Milliseconds 2000
}`

/** What stays behind when full AFK is switched off while the game rests: give it its full speed back. */
const WAKE_SCRIPT = (pid: number) => `
Add-Type -Namespace Blossom -Name Win -MemberDefinition '[DllImport("kernel32.dll")] public static extern bool SetProcessInformation(IntPtr p, int kind, uint[] state, int size);'
[void][Blossom.Win]::SetProcessInformation((Get-Process -Id ${Math.trunc(pid)}).Handle, 4, [uint32[]](1, 1, 0), 12)`

const powershell = (script: string) => spawn('powershell.exe', ['-NoLogo', '-NoProfile', '-NonInteractive', '-Command', script], { windowsHide: true, stdio: ['ignore', 'pipe', 'ignore'] })

export class BedrockRest {
  private helper: ChildProcess | null = null
  private pid = 0

  /** Called every few seconds while the game runs, so the switch works in the middle of it, too. */
  follow(pid: number, wanted: boolean): void {
    if (wanted && !this.helper) {
      this.pid = pid
      const helper = this.helper = powershell(REST_SCRIPT(pid))
      helper.stdout?.resume()
      helper.on('error', () => {})
      helper.on('exit', () => { if (this.helper === helper) this.helper = null })
    } else if (!wanted && this.helper) {
      this.stop()
      powershell(WAKE_SCRIPT(this.pid)).on('error', () => {})
    }
  }

  stop(): void {
    const helper = this.helper
    this.helper = null
    helper?.kill()
  }
}
