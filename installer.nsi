; Installs for the current user only: no administrator rights, and the built-in updater can replace the files later.
; makensis /DVERSION=0.1.0-beta installer.nsi   (called by build.ps1)
Unicode true
!include "MUI2.nsh"
!define NAME "Masterline Hunter"
!define KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\MasterlineHunter"
Name "${NAME}"
OutFile "build\release\MasterlineHunter-Setup.exe"
InstallDir "$LOCALAPPDATA\Programs\Masterline Hunter"
RequestExecutionLevel user
!searchreplace NUMBER "${VERSION}" "-beta" ""
VIProductVersion "${NUMBER}.0"
VIAddVersionKey "ProductName" "${NAME}"
VIAddVersionKey "FileDescription" "${NAME} Installer"
VIAddVersionKey "CompanyName" "Lunar0710"
VIAddVersionKey "FileVersion" "${VERSION}"
VIAddVersionKey "LegalCopyright" "https://lunar0710.github.io/Crystal/hunter.html"
SetCompressor /SOLID lzma
BrandingText "${NAME} ${VERSION}"
!define MUI_ICON "icon.ico"
!define MUI_UNICON "icon.ico"
!define MUI_FINISHPAGE_RUN "$INSTDIR\MasterlineHunter.exe"
!define MUI_FINISHPAGE_RUN_TEXT "${NAME} starten"
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "German"

; Asks to close a running app instead of killing it.
!macro CloseApp ID
  again${ID}:
  IfFileExists "$INSTDIR\MasterlineHunter.exe" 0 done${ID}
  ClearErrors
  FileOpen $0 "$INSTDIR\MasterlineHunter.exe" a
  IfErrors 0 free${ID}
  MessageBox MB_RETRYCANCEL|MB_ICONINFORMATION "Bitte schließ Masterline Hunter und klick dann auf Wiederholen." /SD IDCANCEL IDRETRY again${ID}
  Abort
  free${ID}:
  FileClose $0
  done${ID}:
!macroend

Section
  !insertmacro CloseApp I
  RMDir /r "$INSTDIR\_internal"
  SetOutPath "$INSTDIR"
  File /r "build\dist\MasterlineHunter\*"
  WriteUninstaller "$INSTDIR\Uninstall.exe"
  CreateShortcut "$SMPROGRAMS\${NAME}.lnk" "$INSTDIR\MasterlineHunter.exe"
  CreateShortcut "$DESKTOP\${NAME}.lnk" "$INSTDIR\MasterlineHunter.exe"
  WriteRegStr HKCU "${KEY}" "DisplayName" "${NAME}"
  WriteRegStr HKCU "${KEY}" "DisplayVersion" "${VERSION}"
  WriteRegStr HKCU "${KEY}" "DisplayIcon" "$INSTDIR\MasterlineHunter.exe"
  WriteRegStr HKCU "${KEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "${KEY}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
  WriteRegDWORD HKCU "${KEY}" "NoModify" 1
  WriteRegDWORD HKCU "${KEY}" "NoRepair" 1
SectionEnd

Section "Uninstall"
  !insertmacro CloseApp U
  ; The folder is fixed (there is no page to choose one), so everything in it is ours. The progress in %APPDATA% stays.
  RMDir /r "$INSTDIR"
  Delete "$SMPROGRAMS\${NAME}.lnk"
  Delete "$DESKTOP\${NAME}.lnk"
  DeleteRegKey HKCU "${KEY}"
SectionEnd
