' Ưu tiên EXE có runtime đi kèm; nếu chưa đóng gói, chạy JAR bằng javaw.
Option Explicit

Dim fso, shell, projectDir, exePath, jarPath, packagedJarPath, sqliteJarPath, javawPath, runReleaseJar
Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")

projectDir = fso.GetParentFolderName(WScript.ScriptFullName)
exePath = fso.BuildPath(projectDir, "Releases\DaiChienBienSau\DaiChienBienSau.exe")
jarPath = fso.BuildPath(projectDir, "Releases\DaiChienBienSau.jar")
packagedJarPath = fso.BuildPath(projectDir, "Releases\DaiChienBienSau\app\DaiChienBienSau.jar")
sqliteJarPath = fso.BuildPath(projectDir, "lib\sqlite-jdbc-3.50.1.0.jar")

runReleaseJar = fso.FileExists(jarPath)
If runReleaseJar And fso.FileExists(exePath) And fso.FileExists(packagedJarPath) Then
    runReleaseJar = fso.GetFile(jarPath).DateLastModified > fso.GetFile(packagedJarPath).DateLastModified
End If

javawPath = ""
If shell.Environment("Process").Item("JAVA_HOME") <> "" Then
    javawPath = fso.BuildPath(fso.BuildPath(shell.Environment("Process").Item("JAVA_HOME"), "bin"), "javaw.exe")
    If Not fso.FileExists(javawPath) Then javawPath = ""
End If
If javawPath = "" Then
    On Error Resume Next
    javawPath = shell.RegRead("HKLM\SOFTWARE\JavaSoft\JDK\CurrentVersion")
    If javawPath <> "" Then
        javawPath = shell.RegRead("HKLM\SOFTWARE\JavaSoft\JDK\" & javawPath & "\JavaHome")
        javawPath = fso.BuildPath(fso.BuildPath(javawPath, "bin"), "javaw.exe")
        If Not fso.FileExists(javawPath) Then javawPath = ""
    End If
    On Error GoTo 0
End If
If javawPath = "" Then
    Dim javaBase, javaDir, javaFolders, javaFolder, candidate
    javaBase = fso.BuildPath(shell.Environment("Process").Item("ProgramFiles"), "Java")
    If fso.FolderExists(javaBase) Then
        Set javaDir = fso.GetFolder(javaBase)
        Set javaFolders = javaDir.SubFolders
        For Each javaFolder In javaFolders
            candidate = fso.BuildPath(fso.BuildPath(javaFolder.Path, "bin"), "javaw.exe")
            If fso.FileExists(candidate) Then
                javawPath = candidate
                Exit For
            End If
        Next
    End If
End If
If javawPath = "" Then
    checkResult = shell.Run("cmd /c where javaw >nul 2>nul", 0, True)
    If checkResult = 0 Then javawPath = "javaw"
End If

If runReleaseJar Then
    If Not fso.FileExists(sqliteJarPath) Then
        MsgBox "Không tìm thấy thư viện SQLite cần thiết:" & vbCrLf & sqliteJarPath, vbCritical, "Đại Chiến Biển Sâu"
        WScript.Quit 1
    End If
    shell.CurrentDirectory = projectDir
    If javawPath = "" Then
        MsgBox "Bản JAR mới cần Java 17 trở lên. Hãy cài Java và thêm javaw vào PATH.", vbExclamation, "Đại Chiến Biển Sâu"
        WScript.Quit 1
    End If
    shell.Run """" & javawPath & """ -jar """ & jarPath & """", 0, False
    WScript.Quit 0
End If

If fso.FileExists(exePath) Then
    shell.CurrentDirectory = projectDir
    shell.Run """" & exePath & """", 0, False
    WScript.Quit 0
End If

If Not fso.FileExists(jarPath) Then
    MsgBox "Không tìm thấy tệp game:" & vbCrLf & jarPath, vbCritical, "Đại Chiến Biển Sâu"
    WScript.Quit 1
End If

If Not fso.FileExists(sqliteJarPath) Then
    MsgBox "Không tìm thấy thư viện SQLite cần thiết:" & vbCrLf & sqliteJarPath, vbCritical, "Đại Chiến Biển Sâu"
    WScript.Quit 1
End If

shell.CurrentDirectory = projectDir
If javawPath = "" Then
    MsgBox "Game cần Java 17 trở lên. Hãy cài Java và thêm javaw vào PATH.", vbExclamation, "Đại Chiến Biển Sâu"
    WScript.Quit 1
End If

shell.Run """" & javawPath & """ -jar """ & jarPath & """", 0, False
