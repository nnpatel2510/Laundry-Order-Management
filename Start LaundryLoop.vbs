Option Explicit

Dim shell, fileSystem, projectFolder, starterPath, powershellPath, command, result
Set shell = CreateObject("WScript.Shell")
Set fileSystem = CreateObject("Scripting.FileSystemObject")

projectFolder = "C:\Users\Admin\OneDrive\Desktop\laundry-order-management-system"
starterPath = "C:\Users\Admin\Documents\Codex\Start-LaundryLoop.ps1"
powershellPath = "C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe"

If Not fileSystem.FolderExists(projectFolder) Or Not fileSystem.FileExists(starterPath) Then
    MsgBox "The LaundryLoop project or its start file could not be found.", vbExclamation, "LaundryLoop"
    WScript.Quit 1
End If

shell.Popup "Starting LaundryLoop. The website will open when it is ready.", 3, "LaundryLoop", 64
command = Chr(34) & powershellPath & Chr(34) & " -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File " & Chr(34) & starterPath & Chr(34)
result = shell.Run(command, 0, True)

If result = 0 Then
    shell.Run "http://127.0.0.1:5173", 1, False
Else
    MsgBox "LaundryLoop could not start. Please check the startup logs in:" & vbCrLf & _
           "C:\Users\Admin\Documents\Codex\LaundryLoopRuntime", vbExclamation, "LaundryLoop"
End If
