# PlayerSync

複数のMinecraftサーバー間でプレイヤーのインベントリとエンダーチェストデータを同期するBukkit/Spigot/Paperプラグインです。

## 概要

PlayerSyncは、MySQLデータベースを使用して複数のサーバー間でプレイヤーのインベントリとエンダーチェストデータを同期します。プレイヤーがサーバーに参加すると自動的にデータを読み込み、退出時にデータを保存します。

## 対応バージョン

- **Minecraft**: 1.21.x
- **サーバー**: Bukkit, Spigot, Paper
- **Java**: Java 21以上

## インストール

1. [リリースページ](https://github.com/Harukoto-Project/Player-Sync/releases)から最新の`PlayerSync-X.X.X.jar`をダウンロード
2. サーバーの`plugins`フォルダに配置
3. サーバーを起動してプラグインを読み込み
4. `plugins/PlayerSync/config.yml`を編集してデータベース設定を行います
5. サーバーを再起動

## データベースセットアップ

PlayerSyncを使用するには、MySQLデータベースが必要です。

### MySQLデータベースの作成

```sql
CREATE DATABASE player_sync CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

## 設定ファイル

### config.yml

`plugins/PlayerSync/config.yml`を編集して設定を行います。

```yaml
mysql:
  # MySQLサーバーのホスト名
  host: localhost
  
  # MySQLサーバーのポート番号
  port: 3306
  
  # MySQLのユーザー名
  username: root
  
  # MySQLのパスワード
  password: password
  
  # 使用するデータベース名
  database: player_sync
  
  # SSL接続を使用するか
  useSSL: false

settings:
  # 読み取り専用モード（true: データを読み込むのみ、false: 読み書き両方）
  read-only: false
  
  # サーバー識別用のUUID（空欄の場合、自動生成されます）
  uuid: ""
  
  # 自動同期間隔（秒単位）
  # 指定した間隔で全オンラインプレイヤーのデータを自動保存します
  auto-sync-interval: 60
```

#### settings

**read-only** (デフォルト: false)
- `true`: データベースから読み込むのみ（保存しない）
- `false`: データベースへの読み書き両方を行う
- 複数サーバーで使用する場合、1つのサーバーだけを`false`に設定し、他は`true`にすることも可能です

**uuid** (オプション)
- サーバー識別用のUUID
- 空欄の場合、自動的に生成されます
- 一度生成されると`config.yml`に保存されます

**auto-sync-interval** (推奨: 60)
- 自動同期の間隔（秒単位）
- 指定した間隔で全オンラインプレイヤーのデータを自動保存します
- プレイヤーが退出したときは必ず保存されるため、この設定は定期的なバックアップ目的です
- `0`以下に設定すると自動同期は無効になります

## メッセージファイル

`plugins/PlayerSync/messages.yml`には、プラグインが出力するログメッセージが含まれています。このファイルを編集することで、メッセージをカスタマイズできます。

## 使い方

### 基本的な使い方

1. データベースをセットアップ
2. `config.yml`でデータベース接続情報を設定
3. サーバーを起動
4. プレイヤーが参加すると自動的にインベントリとエンダーチェストデータが読み込まれます
5. プレイヤーが退出すると自動的にデータが保存されます

### 複数サーバーでの使用

1. すべてのサーバーで同じデータベースを使用するように設定
2. 各サーバーの`uuid`を異なる値に設定（自動生成でも可）
3. 通常はすべてのサーバーで`read-only: false`を設定
4. 1つのサーバーのみが保存を行う場合は、他のサーバーを`read-only: true`に設定

## トラブルシューティング

### データベース接続エラー

- MySQLサーバーが起動しているか確認
- ホスト名、ポート、ユーザー名、パスワードが正しいか確認
- ファイアウォールでMySQLのポートが開放されているか確認

### データが同期されない

- すべてのサーバーが同じデータベースを使用しているか確認
- `read-only`設定を確認
- データベースの権限を確認

### パフォーマンスの問題

- `auto-sync-interval`の値を大きくする（例: 120秒）
- MySQL接続プールの設定を調整

## ライセンス

このプロジェクトは Apache License 2.0 の下で公開されています。

詳細については [LICENSE](LICENSE) ファイルを参照してください。

## サポート

問題が発生した場合は、[GitHub Issues](https://github.com/Harukoto-Project/Player-Sync/issues)で報告してください。

## リンク
- [Discord](https://discord.gg/CbNpGK8VV6)
- [公式ウェブサイト](https://www.harukoto.jp/project/minecraft/player-sync)
- [GitHub](https://github.com/Harukoto-Project/Player-Sync)

