# Android Studio と SDK だけでビルドする (Gradle 不要)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
Set-Location $PSScriptRoot
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$bt = "$sdk\build-tools\36.0.0"
$jar = "$sdk\platforms\android-36\android.jar"
$env:JAVA_HOME = "$env:ProgramFiles\Android\Android Studio\jbr"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

if (Test-Path build) { Remove-Item build -Recurse -Force }
New-Item -ItemType Directory build\classes | Out-Null
& "$bt\aapt2.exe" compile --dir res -o build\res.zip
& "$bt\aapt2.exe" link -I $jar --manifest AndroidManifest.xml -o build\base.apk build\res.zip
$src = (Get-ChildItem src -Recurse -Filter *.java).FullName
& javac -encoding UTF-8 --release 17 -classpath $jar -d build\classes $src
$classes = (Get-ChildItem build\classes -Recurse -Filter *.class).FullName
& "$bt\d8.bat" --release --min-api 33 --lib $jar --output build $classes
& jar uf build\base.apk -C build classes.dex
& "$bt\zipalign.exe" -f 4 build\base.apk build\aligned.apk

# 同じ鍵で署名しないと上書き更新できないので、鍵は残しておく
if (-not (Test-Path debug.keystore)) {
    & keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Debug"
}
& "$bt\apksigner.bat" sign --ks debug.keystore --ks-pass pass:android --out cover-dpi.apk build\aligned.apk
Write-Host "OK: $PSScriptRoot\cover-dpi.apk"
