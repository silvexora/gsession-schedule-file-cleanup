# GroupSession Schedule File Cleanup Plugin

GroupSession のスケジュールは残したまま、一定期間を過ぎたスケジュール添付ファイルだけを削除するためのプラグインです。

## 目的

GroupSession のスケジュールに添付ファイルを登録できるようになったあと、過去予定の添付ファイルが残り続けるとディスク使用量が増えます。
このプラグインでは、スケジュール本文や予定データは削除せず、添付ファイルの紐付けとバイナリ情報だけを削除対象にします。

## 操作フロー

1. 管理者が保持期間を指定します。
   - 例: 予定終了日から 90 日経過
2. 「削除対象を確認」を実行します。
3. 対象一覧を表示します。
   - スケジュール SID
   - スケジュールタイトル
   - 予定終了日
   - 添付ファイル SID
   - ファイル名
   - ファイルサイズ
   - ファイルダウンロードリンク
4. 管理者が内容を確認します。
5. 必要に応じて「バックアップZIP作成」を押し、対象ファイルをZIPで保存します。
6. 「削除実行」を押した場合のみ削除します。
7. 物理ファイルも退避したい場合は、確認チェック後に「物理削除(退避)」を押します。

この二段階方式により、いきなり削除せずに対象を確認できます。

## 削除対象の考え方

各予定に紐づく添付:

- `SCH_DATA.SCD_SID`
- `SCH_DATA.SCD_TO_DATE`
- `SCH_BIN.SCD_SID`
- `SCH_BIN.BIN_SID`
- `CMN_BINF.BIN_SID`

`SCH_BIN` は通常予定だけでなく、繰り返し予定から展開された各予定にも紐づきます。
今回確認したテストデータでは、2025年1月6日から2026年6月1日までの各月曜予定が `SCH_DATA` に展開され、全行が `SCH_BIN.BIN_SID = 6` を共有していました。

繰り返し設定本体に紐づく添付:

- `SCH_EXDATA.SCE_SID`
- `SCH_EXDATA.SCE_DATE_TO`
- `SCH_EXDATA_BIN.SCE_SID`
- `SCH_EXDATA_BIN.BIN_SID`
- `CMN_BINF.BIN_SID`

画面の「削除検索対象」で通常スケジュール添付と繰り返し/拡張スケジュール添付を選択できます。
どちらもデフォルトはオンです。

```text
削除検索対象
☑ 通常/繰り返し展開後の各予定添付 SCH_BIN
☑ 繰り返し設定本体の添付 SCH_EXDATA_BIN
```

`SCH_EXDATA_BIN` は、繰り返し予定全体の終了日 `SCH_EXDATA.SCE_DATE_TO` が指定日数を経過した場合だけ対象にします。
繰り返し予定の途中回だけを理由に `SCH_EXDATA_BIN` の親添付を削除すると、未来回の添付も壊れるためです。

## 削除処理

削除実行時は以下の順で処理します。

1. 指定日数から基準日時を計算します。
   - 例: 90 日なら `現在日時 - 90日`
2. `SCH_DATA.SCD_TO_DATE` が基準日時より古い添付ファイルを再検索します。
3. `SCH_BIN` の紐付けを削除します。
4. 対象に含まれる場合は `SCH_EXDATA_BIN` の紐付けを削除します。
5. 他の `SCH_BIN` / `SCH_EXDATA_BIN` 参照が残っていない `CMN_BINF` だけ、`BIN_JKBN` を `GSConst.JTKBN_DELETE` に更新します。
6. 実行ログを保存します。

削除対象の再検索時にもスケジュールタイトルを取得します。
このタイトルは一覧表示、バックアップZIP内のフォルダ名、バックアップ明細に利用します。

物理ファイルの削除は GroupSession 既存の論理削除済みバイナリ削除処理に任せます。
最初から物理削除まで実行すると復旧が難しいため、このプラグインでは論理削除までを基本にします。

## 物理削除(退避)

「物理削除(退避)」は、対象添付の紐付け削除と論理削除を行ったあと、参照が残っていない物理ファイルだけを退避フォルダへ移動します。
即時に完全削除せず、復旧できるようにファイル移動とログ出力を行います。
通常の「削除実行」を先に押した場合でも、その時点で物理退避候補を記録するため、あとから「物理削除(退避)」を実行できます。

実行条件:

- 「表示された対象を確認しました。」にチェックしていること
- 対象ファイルがこの画面の検索条件に含まれていること
- `SCH_BIN` / `SCH_EXDATA_BIN` の参照が残っていないこと
- `CMN_BINF.BIN_JKBN` が削除状態になっていること

物理退避候補の記録:

- テーブル: `SFC_PHYSICAL_CANDIDATE`
- 通常の「削除実行」時、または「物理削除(退避)」時に候補を記録します。
- 退避に成功したファイルは候補から削除します。

退避先:

```text
WEB-INF/sfc_physical_delete/yyyyMMdd_HHmmss/
  files/
    BIN_SID
  restore_manifest.csv
  restore.ps1
```

`restore_manifest.csv` には以下を出力します。

- 退避日時
- 添付ファイル SID
- 元ファイル名
- ファイルサイズ
- 元の物理ファイルパス
- 退避先ファイルパス

復旧する場合は、退避フォルダ内の `restore.ps1` を管理者権限の PowerShell で実行します。
このスクリプトは退避ファイルを元の物理ファイルパスへ戻します。

注意:

- 物理削除(退避)は、通常の「削除実行」より強い操作です。
- GroupSession 側のDB状態は削除済みのままなので、復旧後に再利用する場合はDB状態も確認してください。
- 退避フォルダはバックアップが不要になったことを確認してから手動で削除してください。

## バックアップZIP

対象一覧を表示したあと、「バックアップZIP作成」を押すと対象添付ファイルをZIPでダウンロードします。

ZIP内の構成:

```text
manifest.csv
スケジュールSID_スケジュールタイトル/
  BIN_SID_ファイル名
```

`manifest.csv` の先頭には、バックアップ実行条件を出力します。

```text
backup_created_at,2026-06-17 22:30:15
keep_days,90
border_datetime,2026-03-19 22:30:15
target_period_from,2025-01-06 18:00:00
target_period_to,2026-03-16 18:00:00
```

- `backup_created_at`: ZIPを作成した日時です。
- `keep_days`: 画面で指定した保持日数です。
- `border_datetime`: 削除対象判定の境界日時です。予定終了日がこの日時より古い添付が対象になります。
- `target_period_from`: 今回ZIPバックアップ対象になった添付付き予定の中で、一番古い予定終了日時です。
- `target_period_to`: 今回ZIPバックアップ対象になった添付付き予定の中で、一番新しい予定終了日時です。

`target_period_from` は GroupSession の利用開始日ではありません。
2023年から利用していても、2023年の添付付き予定が今回の削除対象に含まれる場合だけ、2023年の日付になります。

その下に、対象一覧として以下を出力します。

- スケジュール SID
- スケジュールタイトル
- 予定終了日
- 添付ファイル SID
- ファイル名
- ファイルサイズ

バックアップZIPは対象ファイル数やサイズによって重くなるため、画面に処理中メッセージを表示します。

## 一覧サマリー

削除対象一覧の先頭に以下を表示します。

- 対象行数
- 対象ファイル数
- 対象ファイル合計
- 容量削減見込み

`対象ファイル合計` は一覧に含まれるユニークな `BIN_SID` の合計サイズです。
`容量削減見込み` は、その実行で全参照がなくなり `CMN_BINF` を論理削除できるファイルだけの合計サイズです。

繰り返し予定で未来回が同じ `BIN_SID` を参照している場合、過去回の `SCH_BIN` 紐付けは削除できますが、容量削減見込みは `0 B` になることがあります。

## 個別ダウンロード

対象一覧の各行に「ダウンロード」リンクを表示します。
クリックすると、その行の添付ファイルをダウンロードします。

ダウンロード時は、指定された保持日数の削除対象に含まれている `BIN_SID` だけを許可します。
任意の `BIN_SID` を直接指定して他の添付ファイルを落とす用途には使えないようにします。

## 安全設計

- 一覧確認なしでは削除しません。
- 削除直前に対象を再検索します。
- 削除実行時は対象を再検索し、その時点で条件に合う添付だけを処理します。
- `SCH_DATA` は削除・更新しません。
- 削除対象は `BIN_JKBN = GSConst.JTKBN_TOROKU` のファイルだけにします。
- `CMN_BINF` を他機能が参照していないか確認してから論理削除します。
- バックアップZIPのフォルダ名にはスケジュールタイトルを利用し、ファイル名に使えない文字は `_` に置換します。

## ファイル構成

- `plugin/schfileclean/plugin.xml`
- `plugin/schfileclean/struts_config.xml`
- `plugin/schfileclean/sql/h2/SFC_CLEANUP_LOG.sql`
- `plugin/schfileclean/src/jp/groupsession/v2/sfc/SfcAttachmentTargetModel.java`
- `plugin/schfileclean/src/jp/groupsession/v2/sfc/SfcAttachmentCleanupDao.java`
- `plugin/schfileclean/src/jp/groupsession/v2/sfc/SfcAttachmentCleanupService.java`
- `plugin/schfileclean/src/jp/groupsession/v2/sfc/SfcAttachmentBackupService.java`
- `plugin/schfileclean/src/jp/groupsession/v2/sfc/SfcPhysicalDeleteTargetModel.java`
- `plugin/schfileclean/src/jp/groupsession/v2/sfc/SfcPhysicalDeleteService.java`
- `plugin/schfileclean/src/jp/groupsession/v2/sfc/sfc010/Sfc010Form.java`
- `plugin/schfileclean/src/jp/groupsession/v2/sfc/sfc010/Sfc010Action.java`
- `plugin/schfileclean/jsp/sfc010.jsp`

Java 部分は GroupSession 配備先の `WEB-INF/classes`、`WEB-INF/lib`、Tomcat の `lib` をクラスパスに入れてコンパイル確認済みです。

## 配置先

プラグインは以下に配置します。

- Web リソース: `C:\Program Files\Apache Software Foundation\Tomcat 9.0\webapps\gsession\schfileclean`
- プラグイン定義: `C:\Program Files\Apache Software Foundation\Tomcat 9.0\webapps\gsession\WEB-INF\plugin\schfileclean`
- Java class: `C:\Program Files\Apache Software Foundation\Tomcat 9.0\webapps\gsession\WEB-INF\classes\jp\groupsession\v2\sfc`

配置前に Tomcat 停止、GroupSession ファイル、DB のバックアップを取ります。

## 使えるようにする手順

1. GroupSession と DB をバックアップします。
2. Tomcat を停止します。
3. アイコンを確認し、Java をコンパイルします。

```powershell
.\build_plugin.ps1
```

`build_plugin.ps1` は、管理メニュー用アイコンが存在しない場合に `generate_icons.ps1` を自動実行します。
既にアイコンがある場合は再生成しません。

4. プラグインファイルを GroupSession 配備先へコピーします。

```powershell
.\install_plugin.ps1
```

5. Tomcat を起動します。
6. 管理者で GroupSession にログインします。
7. 以下を開きます。

```text
http://127.0.0.1/gsession/schfileclean/sfc010.do
```

8. `90` などの日数を入力し、「削除対象を確認」を押します。
9. 一覧を確認します。
10. 問題なければ「表示された対象を確認しました。」にチェックして「削除実行」を押します。

## 注意

- GroupSession の表示順テーブル `CMN_TDISP.TDP_PID` は 10 文字までなので、プラグインIDは `schfclean` にしています。URL用フォルダ名は `schfileclean` のままです。
- `install_plugin.ps1` は `C:\Program Files` 配下へコピーするため、管理者権限の PowerShell で実行してください。
- 初回は本番環境ではなく、バックアップ済み環境またはテスト環境で確認してください。
- 通常スケジュール添付 `SCH_BIN` と繰り返し/拡張スケジュール添付 `SCH_EXDATA_BIN` は、画面のチェックボックスで対象選択できます。
- `CMN_BINF` は他のスケジュール添付参照が残っている場合、論理削除しない条件を入れています。

## アイコン作成

管理メニュー用アイコンは `build_plugin.ps1` 実行時に存在チェックされ、未作成の場合は自動生成されます。
手動で再生成したい場合は以下を実行します。

```powershell
.\generate_icons.ps1
```

生成先:

- `plugin/schfileclean/web/images/menu_icon.png`
- `plugin/schfileclean/web/images/menu_icon.gif`
