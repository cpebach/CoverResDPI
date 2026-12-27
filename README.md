# CoverResDPI

Galaxy Z Flip5 のカバー画面の表示を、PCなしで切り替える試作アプリです。root化は不要です。

| アプリ | 変更するもの | 相当するコマンド |
|---|---|---|
| カバー解像度 (`cover-res`) | 解像度 | `wm size -d 1` |
| カバーDPI (`cover-dpi`) | DPI | `wm density -d 1` |

プリセットを選んでから10秒以内に「この表示にする」を押すと確定し、押さなければ元に戻ります。

## 対応端末

Galaxy Z Flip5 専用です。SCG23 (Android 16) で動作を確認しました。
解像度の標準値が 748x720 のカバー画面が見つからない端末では、何も変更しません。

## インストール

1. [Releases](../../releases) から使いたいAPKをダウンロードします。
2. PCとADBで接続し、インストールします。

   ```
   adb install cover-res.apk
   adb install cover-dpi.apk
   ```

3. 入れたアプリに権限を付与します。必要なのは最初の一度だけです。

   ```
   adb shell pm grant local.coverres android.permission.WRITE_SECURE_SETTINGS
   adb shell pm grant local.coverdpi android.permission.WRITE_SECURE_SETTINGS
   ```

Playプロテクトの確認が出ることがあります。使用している非公開APIが古いAndroid向けのアプリにしか
許可されず、targetSdk を 26 にしているためと考えられます。

## 注意

- 無保証の試作品です。自己責任で使ってください。
- 変更した値はアプリを削除しても残ります。削除する前に「標準」に戻してください。
- 確認待ちの10秒間に端末を再起動すると、次にアプリを開くまで元に戻りません。
- 解像度を変えると、画面の端に黒い枠が残ることがあります。
- 非公開APIを使っているため、OSの更新で動かなくなる可能性があります。

操作できなくなったときは、PCから戻せます。

```
adb shell wm size reset -d 1
adb shell wm density reset -d 1
```

## ビルド

Windows と PowerShell 7 が必要です。Android Studio と、SDK の Platform 36・Build-Tools 36.0.0 を入れて実行します。

```
pwsh cover-res/build.ps1
pwsh cover-dpi/build.ps1
```

署名鍵は初回に自動で作られます。配布版とは鍵が違うため、配布版に上書きインストールはできません。
