# RecordMusic

Android 15（API 35）に対応した、レコードプレイヤー（ターンテーブル）風のローカル音楽プレイヤーアプリです。
Jetpack Compose + Media3 (ExoPlayer) で構築されており、GitHub Actions による自動ビルド（APK生成）に対応しています。

## 主な機能

- **レコード風ターンテーブルUI**
  - 再生中はレコード盤が慣性付きで回転し、一時停止するとその角度で停止します（再生速度にも連動）。
  - レコード盤の中央にアルバムジャケットを大きく表示。右上のボタンから **「クラシック盤（中央ジャケット）」** と **「ピクチャー盤（全面ジャケット＋音溝）」** を切り替え可能です。
  - 光源方向を保ったまま盤面に沿って揺れる音溝の光沢表現と、再生位置に応じて外周から内周へ移動するトーンアーム（針）を搭載しています。
  - 曲・アルバムの切り替え時、およびレコード盤の**左右スワイプ**時に、レコードがスライドして入れ替わり、トーンアームが一旦持ち上がるアニメーションが再生されます。
- **音楽プレイヤーの基本・便利機能**
  - 端末内の音楽ファイル（MP3 / M4A / FLAC / WAV / OGG 等）の自動読み込み・バックグラウンド再生・ロック画面／通知コントロール
  - 再生 / 一時停止 / 次の曲 / 前の曲（3秒以上再生中は頭出し） / シークバー
  - シャッフル / リピート（OFF / 全曲 / 1曲）
  - アルバム一覧・曲一覧・リアルタイム検索・並び替え（タイトル / アーティスト / 追加日 / 再生時間）
  - お気に入り登録・カスタムプレイリスト作成／削除／曲の追加・除外
  - 再生キュー表示（ジャンプ・削除）
  - イコライザー（フラット / ウォーム・レコード / ベース強調 / ボーカル / ロック / ジャズ）
  - 再生速度変更（0.75x 〜 2.0x）
  - スリープタイマー（15分 / 30分 / 60分 / この曲で停止）
  - 端末に音楽がない場合や動作確認時にすぐ試せる **デモ盤プレビューモード（無音）**

## 動作環境

- 対応OS: Android 8.0（API 26）〜 Android 15（API 35）
- `compileSdk`: 35 / `targetSdk`: 35
- 言語・技術: Kotlin 2.0.21, Jetpack Compose (Material 3), Media3 1.4.1, JDK 17

## GitHubでの使い方（自動APKビルド）

1. このZIPを展開し、中の `RecordMusic` フォルダの内容を GitHub の新規リポジトリへアップロード（push）します。
2. リポジトリの **Actions** タブを開くと、`Android Build (RecordMusic)` ワークフローが自動実行されます。
3. ビルド成功後、ワークフロー結果の下部にある **Artifacts** から `RecordMusic-debug-apk` をダウンロードし、展開した `app-debug.apk` をAndroid端末にインストールして使用できます。

※ ワークフローでは `gradle/actions/setup-gradle@v4`（Gradle 8.9）を使用しているため、`gradle-wrapper.jar` が未生成の状態でも GitHub Actions 上でそのままビルドできます。

## ローカル（Android Studio）で開く場合

1. Android Studio（最新安定版・JDK 17以上）で `RecordMusic` フォルダを開きます。
2. Gradle Sync を完了させます（ローカルで `./gradlew` を使いたい場合は `gradle wrapper` を1回実行すると `gradle/wrapper/gradle-wrapper.jar` が生成されます）。
3. Android 15 実機またはエミュレータを選んで **Run** します。

## Android 15での権限

初回起動時に以下をリクエストします。
- `READ_MEDIA_AUDIO`（音楽ファイルの読み込み。Android 12以下は `READ_EXTERNAL_STORAGE`）
- `POST_NOTIFICATIONS`（通知バー／ロック画面での再生コントロール表示）

## フォルダ構成

```text
RecordMusic/
├── .github/workflows/android-build.yml   # GitHub Actions 自動ビルド設定
├── gradle/libs.versions.toml             # 依存関係バージョン管理
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── res/                              # アイコン・テーマ・文字列リソース
│   └── java/com/recordmusic/app/
│       ├── MainActivity.kt               # Edge-to-Edge 対応エントリーポイント
│       ├── RecordMusicApp.kt
│       ├── data/                         # データモデル・MediaStore読み込み・設定保存
│       ├── service/PlaybackService.kt    # Media3 バックグラウンド再生・EQ制御
│       ├── viewmodel/MusicViewModel.kt   # 再生制御・状態管理・ジャケットキャッシュ
│       └── ui/
│           ├── theme/                    # ダークレコード調テーマ
│           ├── components/               # ターンテーブル・操作ボタン・ミニプレイヤー・ダイアログ
│           └── screens/                  # プレイヤー画面・曲/アルバム/プレイリスト画面
└── README.md
```
