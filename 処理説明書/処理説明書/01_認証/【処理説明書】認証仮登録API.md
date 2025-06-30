<!-- omit in toc -->
# 認証仮登録API

## 1. 概要

- 新規会員登録の際、ログインID(メールアドレス)とパスワードとメール受信設定（オプトイン/オプトアウト）を仮登録しつつ、ワンタイムパスワードをメール送信するAPI。
- 仮登録情報をセッションに一時的に保管する。
- 会員サイト基盤へログインIDの重複チェックを行いメールアドレス及びパスワードの利用が可能であることを確認する。

> URL: /v1/without-auth/auth/pre-register

## 2. インプット・アウトプット

### 2.1. インプット

```json
{
  "loginId" : "aaaa@gmail.com",
  "password " : "Password123",
  "opt" : "OUT"
}
```

### 2.2. アウトプット

#### 2.2.1. 正常終了時

```json
{}
```

#### 2.2.2. 異常終了時

```json
{
  "processingTime": "string",
  "errorCode": "string"
}
```

## 3. 処理

### 3.1. 入力値のバリデーションチェック

インプット項目に対して、以下のバリデーションチェックを順に実施する。
チェック内容に該当する項目が1件でも存在した時点で処理を終了する。（エラー処理：No.1）

#### 3.1.1. loginId

「【処理説明書】共通処理」の2項を参照

#### 3.1.2. password

「【処理説明書】共通処理」の1項を参照

#### 3.1.3. opt

- IN or OUTであること。

### 3.2. ユーザーの存在チェック

#### 3.2.1 認証情報トランザクショナルテーブルでのチェック

認証情報トランザクショナルテーブルに`LOGIN_ID=インプット.loginId`のレコードがすでに存在する場合、処理終了する。（エラー処理：No.2）
※ 3月3日 以降 ログインしたことがない会員

#### 3.2.2  ログインIDの重複チェックを行う

会員サイト基盤:「OPS0001_会員情報の重複チェックを行う」で下記の通りログインIDの重複チェックを行う。
重複チェックに失敗(すでに同一ログインIDが存在している)した場合は処理を終了する。（エラー処理.No3）

リクエスト設定内容の詳細は、下記Excelファイル参照。
> Teams > BLS(Benesse Library System) > A1_ScrumTeam > 30_設計 > 38_外部基盤 > 01_会員サイト基盤 > 01_IN_OUT項目書 > 02_会員情報の重複チェック > 【機密】OPS0001_サービス入出力_会員情報の重複チェックを行う.xlsx
なお、EBMHeaderに設定するシステムIDは下記参照。
> Teams > BLS(Benesse Library System) > A1_ScrumTeam > 30_設計 > 38_外部基盤 > 各基盤のシステム受付ID一覧.xlsx

- パターン1_ログインIDチェックの通り設定する
- {}で記載している項目にはセッションに保持している同名の項目の値を設定する

| No  | 階層 | パラメータ名           | パラメータ名称   | 必須・任意 | 編集内容                                          |
| --- | ---- | ---------------------- | ---------------- | ---------- | ------------------------------------------------- |
| 1   | 3    | recordSetStart         | 検索開始位置     | 必須       | "1"固定                                           |
| 2   | 3    | recordSetCount         | 返却指定数       | 必須       | "1"固定                                           |
| 3   | 5    | operatorCode           | オペレータコード | 必須       | "BLS"固定                                         |
| 4   | 5    | acquisitionTimeStamp   | 入手TS           | 必須       | システム日付（例.2024-11-29-12.34.56.000000形式） |
| 5   | 5    | loginID                | ログイン ID      | 必須       | セッション.loginId                                |
| 6   | 5    | SiteDiscriminationCode | サイト種別コード | 必須       | "BLS"固定                                         |

- 「OPS0001_会員情報の重複チェックを行う」の返却値を元にログインIDの重複判定を行う

| 判定結果                   | 処理                                                   |
| -------------------------- | ------------------------------------------------------ |
| 検索件数=0 かつ 取得件数=0 | 後続の処理に進む                                       |
| 上記以外                   | 重複チェックエラーとして処理を終了（エラー処理：No.3） |

### 3.3. ワンタイムパスワード発番

ワンタイムパスワード発番の要件は以下の通りである。

- 半角数字6桁である
- ランダムな数字である
- 各ユーザーに対して、1分以内の再発番は不可（エラー処理：No.4）
- 同一のメールアドレスに設定されているワンパスと同一のワンパス発行は不可

### 3.4. パスワードの暗号化

会員サイト基盤への認証登録のため可逆暗号化（AES暗号化方式）パスワードを作成しておく。
※ パスワード + ソルト をした文字列に対して、暗号化すること。

### 3.5. DBに登録

#### 3.5.1. 認証情報の仮登録

ワンタイムパスワードテーブルに、ワンタイムパスワードを含む認証情報を一時的に登録する。  
`MAIL_ADDRESS=インプット.loginId`、`MAIL_TYPE=LOGIN_ID`のレコードが存在するか判定。

| 判定結果   | 処理             |
| ---------- | ---------------- |
| 存在する   | 該当カラムを更新 |
| 存在しない | インサート       |

会員サイト基盤への認証登録のため可逆暗号化されたパスワードとして
既存の「ENCRYPTED_PASSWORD」項目に一時的に保存するように改訂
※ OPT情報は、IN/OUTから、bit型に変換すること。

```sql
MERGE INTO T_ONE_TIME_PASSWORD AS otp
USING (
    VALUES(
        /*[# mb:p="mailAddress"]*/ 'test10@mail.benesse.co.jp' /*[/]*/,
        /*[# mb:p="mailType"]*/ 'LOGIN_ID' /*[/]*/,
        /*[# mb:p="oneTimePassword"]*/ '123457' /*[/]*/,
        /*[# mb:p="encryptedPassword"]*/ 'EncryptedAPass123' /*[/]*/,
        /*[# mb:p="optInFlag"]*/ '1' /*[/]*/
    )
) AS new_data (MAIL_ADDRESS, MAIL_TYPE, ONE_TIME_PASSWORD, ENCRYPTED_PASSWORD, OPT_IN_FLAG)
ON otp.MAIL_ADDRESS = new_data.MAIL_ADDRESS
    AND otp.MAIL_TYPE = new_data.MAIL_TYPE
WHEN MATCHED THEN
    UPDATE SET 
        ONE_TIME_PASSWORD = new_data.ONE_TIME_PASSWORD, 
        ENCRYPTED_PASSWORD = new_data.ENCRYPTED_PASSWORD,
        OPT_IN_FLAG = new_data.OPT_IN_FLAG,
        UPDATED_BY = 'SYSTEM',
        UPDATED_AT = DATEADD(HOUR, 9, SYSUTCDATETIME())
WHEN NOT MATCHED THEN
    INSERT (MAIL_ADDRESS, MAIL_TYPE, ONE_TIME_PASSWORD, ENCRYPTED_PASSWORD, OPT_IN_FLAG ,CREATED_BY, UPDATED_BY)
    VALUES (new_data.MAIL_ADDRESS, new_data.MAIL_TYPE, new_data.ONE_TIME_PASSWORD, new_data.ENCRYPTED_PASSWORD, new_data.OPT_IN_FLAG, 'SYSTEM', 'SYSTEM')
;
```

### 3.6. セッションにインプット.loginIdを登録

セッション登録キーは「本APIのAPIコード」 + "_mailAddressDto" とする

| 階層 | 項目    | 設定値           |
| ------| ------- | ------------------ |
| 1    | メールアドレス情報 | -           |
| 2    | メールアドレス | インプット.loginId |
| 2    | メール種別 | LOGIN_ID |

### 3.7. メール送信

[ワンタイムパスワード通知メールのロジック](../../メール関連/メール一覧.md#1-ワンタイムパスワード通知メール)に従い、以下の変数でメール送信を行う。

| 変数 | 値 |
|------|------|
| mailAddress | インプット.loginId            |
| oneTimePassword | 発番したワンタイムパスワード |
| processName | `新規会員登録` |

### 3.8. 正常終了

空のDTOを返却する。

## 4. エラー処理

| No  | ステータスコード | エラー種別 | メッセージ                                                 | 補足                           |
| --- | ---------------- | ---------- | ---------------------------------------------------------- | ------------------------------ |
| 1   | 400              | 2000       | パラメータエラーです。                                     |                                |
| 2   | 400              | 3004       | 対象の認証情報は既に存在します。                           |                                |
| 3   | 400              | 3004       | 対象の会員情報は既に存在します。                           |                                |
| 4   | 400              | 3000       | 一分以内にワンタイムパスワードを再送信しようとしています。 |                                |
| 5   | 500              | 9999       | 想定外のエラーが発生しました。                             | 上記以外の想定外のエラーの場合 |

※エラーコードの詳細については、[エラーコード定義書](/docs/00_共通/01_エラー定義/エラーコード定義書.md)参照
