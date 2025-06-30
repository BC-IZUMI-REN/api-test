# 【処理説明書】業務日付登録API

| 更新日     | 対応者 | 内容     |
| ---------- | ------ | -------- |
| 2025/03/19 | 小野   | 新規作成 |

## 1. 概要

- 業務日付を登録するAPI。

## 2. インプット・アウトプット

### 2.1. インプット

すべてLocalDateTime型

- 業務日付
- 業務日付の適応開始日時
- 業務日付の適応終了日時

```json
{
  "registerSystemDate" : "yyyy/MM/dd HH:mm:ss",
  "applyStartDate" : "yyyy/MM/dd HH:mm:ss",
  "applyEndDate" : "yyyy/MM/dd HH:mm:ss"
}
```

### 2.2. アウトプット

#### 2.2.1. 正常終了時

```json
{
  "resultCommon": {
    "processingTime": "yyyyMMddHHmmss"
  }
}
```

#### 2.2.2. 異常終了時

```json
{
  "resultCommon": {
    "processingTime": "yyyyMMddHHmmss",
    "errorCode": "EX-XX-XXXXX-XXXX"
  }
}
```

## 3. 処理

### 3.1. 入力値のバリデーションチェック

下記チェックを実施し、チェック内容に該当する項目が1件でも存在した時点で処理を終了する。（エラー処理：No.1）

#### 3.1.1. 必須チェック

下記項目に対し、null or 空文字チェックを行う。

| No  | 項目名   |
| --- | -------- |
| 1   | 業務日付 |

#### 3.1.2. バリデーションチェック

下記項目に対し、入力フォーマットのチェックを実施する。

| No  | 項目名                 | 対象チェック項目 |
| --- | ---------------------- | ---------------- |
| 1   | 業務日付               | 1, 2             |
| 2   | 業務日付の適応開始日時 | 1, 2, 3          |
| 3   | 業務日付の適応終了日時 | 1, 2, 3, 4       |

チェック項目は以下である。

| No  | チェック項目名                                 |
| --- | ---------------------------------------------- |
| 1   | 入力形式が`yyyy/MM/dd HH:mm:ss`でない場合      |
| 2   | 8/99日といった存在しない日付を指定している場合 |
| 3   | 適応開始日時＞＝適応終了日時となっている場合     |
| 4   | 適応終了日時＜現実の日時となっている場合        |

### 3.2. 実行環境のチェック

APIが実行されている環境を確認し、本番環境メインスロットである場合は処理を終了する。（エラー処理：No.2）

### 3.3. 適応終了日時が現実の日付より過去の業務日付を削除する

以下のSQLを実行し、適応終了日時が現実の日付より過去の業務日付を削除する。

```sql
DELETE FROM SYSTEM_DATE
WHERE
    SYSTEM_DATE.APPLY_END_DATE IS NOT NULL
    AND SYSTEM_DATE.APPLY_END_DATE <= /** 《現実の日付》 */
```

### 3.4. 業務日付を登録する

マージインサートで処理する。updateの条件は、インプットがSYSTEM_DATEテーブルに完全一致した場合である。updateする内容は、SYSTEM_DATEテーブルのUPDATED_ATカラムである。

```sql
MERGE INTO SYSTEM_DATE AS SYSTEM_DATE
USING (
    SELECT 
        /** 《インプット.registerSystemDate》 */,
        /** 《インプット.applyStartDate》 */,
        /** 《インプット.applyEndDate》 */
) AS NEW_DATA (SYSTEM_DATE, APPLY_START_DATE, APPLY_END_DATE)
ON (
    SYSTEM_DATE.SYSTEM_DATE = NEW_DATA.SYSTEM_DATE
    AND SYSTEM_DATE.APPLY_START_DATE = NEW_DATA.APPLY_START_DATE
    AND SYSTEM_DATE.APPLY_END_DATE = NEW_DATA.APPLY_END_DATE
)
WHEN MATCHED THEN
    UPDATE SET
        UPDATED_AT = DATEADD(HOUR, 9, SYSUTCDATETIME()),
        UPDATED_BY = 'SYSTEM'
WHEN NOT MATCHED THEN
    INSERT (
        SYSTEM_DATE,
        APPLY_START_DATE,
        APPLY_END_DATE,
        CREATED_BY,
        UPDATED_BY
    ) VALUES (
        NEW_DATA.SYSTEM_DATE,
        NEW_DATA.APPLY_START_DATE,
        NEW_DATA.APPLY_END_DATE,
        'SYSTEM',
        'SYSTEM'
    );
```

## 4. エラー処理

| No  | ステータスコード | エラー種別 | メッセージ                              | 補足                           |
| --- | ---------------- | ---------- | --------------------------------------- | ------------------------------ |
| 1   | 400              | 2000       | パラメータエラーです。                  |                                |
| 2   | 403              | 0002       | このAPIへのアクセスは禁止されています。 |                                |
| 3   | 500              | 9999       | 想定外のエラーが発生しました。          | 上記以外の想定外のエラーの場合 |

※エラーコードの詳細については、[エラーコード定義書](/docs/docs/00_共通/01_エラー定義/エラーコード定義書.md)参照
