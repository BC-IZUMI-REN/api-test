# 【処理説明書】先輩登録API

## 1. 概要

- ログインユーザに紐づく先輩を登録または更新するAPI

    > URL: /v1/with-auth/senior/register

## 2. インプット・アウトプット

### 2.1. インプット

BLS API List（swagger）の「/with-auth/senior/register（先輩登録API）」参照

#### 2.1.1. API実行前の共通処理

当API実行前に共通処理が呼び出されて、inputとして下記を保持している想定
共通処理：共通顧客番号をもとにユーザ基本情報を取得する。取得できなければ処理を終了する。（エラー処理：No.2）

| No | 項目名               |
|----|----------------------|
|  1 | ユーザーID            |
|  2 | 共通顧客番号          |
|  3 | ゼミ会員連携済みフラグ |
|  4 | 契約メンテフラグ      |
|  5 | コースコード      |

### 2.2. アウトプット

BLS API List（swagger）の「/with-auth/senior/register（先輩登録API）」参照

## 3. 処理

### 3.1. 入力チェック

下記チェックを実施し、チェック内容に該当する項目が1件でも存在した時点で処理を終了する。

| No | チェック対象 | チェック内容 | エラー処理No. |
| ---- | ---- | ---- | ---- |
| 1 | 先輩ID | 必須チェック | 1 |

### 3.2. 先輩情報の確認

- インプット.《先輩ID》の存在チェックをする。

    |No|設定項目|設定する値|
    |---|---|---|
    |1|`seniorId`|インプット.《先輩ID》|
    |2|`courseCode`|インプット.《コースコード》|

    ```sql
    SELECT
        count(*)
    FROM
        M_SENIOR
    WHERE
        ID = /*[# mb:p="seniorId"]*/ 1 /*[/]*/
        AND
        COURSE_CODE = /*[# mb:p="courseCode"]*/ 'route' /*[/]*/
        AND
        IS_DELETED = 0
    ;
    ```

- 件数が0件の場合、処理を終了する。（エラー処理：No.2）

### 3.3. ユーザ・先輩紐付情報への登録または更新

- インプット.《先輩ID》とインプット《ユーザID》をもとにユーザ・先輩紐付情報に情報を登録または更新する。尚、パラメータは下記のように設定する。

|No|設定項目|設定する値|
|---|---|---|
|1|`userId`|インプット.《ユーザID》|
|2|`seniorId`|インプット.《先輩ID》|

```sql
MERGE INTO 
    T_USER_SENIOR_ASSOCIATION AS usa 
USING ( 
    VALUES  
        (
            /*[# mb:p="userId"]*/ 1 /*[/]*/, 
            /*[# mb:p="seniorId"]*/ 1 /*[/]*/
        )
    ) AS new_data (USER_ID, SENIOR_ID)
ON 
    usa.USER_ID = new_data.USER_ID
WHEN MATCHED THEN 
    UPDATE SET 
        usa.SENIOR_ID = new_data.SENIOR_ID,
        usa.UPDATED_AT = DATEADD(HOUR, 9, SYSUTCDATETIME()), 
        usa.UPDATED_BY = new_data.USER_ID 
WHEN NOT MATCHED THEN 
    INSERT (
        USER_ID, 
        SENIOR_ID, 
        CREATED_AT, 
        CREATED_BY, 
        UPDATED_AT, 
        UPDATED_BY
    ) 
    VALUES (
        new_data.USER_ID, 
        new_data.SENIOR_ID, 
        DATEADD(HOUR, 9, SYSUTCDATETIME()), 
        new_data.USER_ID, 
        DATEADD(HOUR, 9, SYSUTCDATETIME()), 
        new_data.USER_ID
    )
;
```

### 3.4. レスポンス結果の返却

BaseOutputDtoによるレスポンスを返して処理を終了する。

## 4. エラー処理

| No  | ステータスコード | エラー種別 |メッセージ                           | 補足 |
| --- | -------------- | -----------| ------------------------------------ | ----- |
| 1   | 400            | 2000       | パラメータエラーです。 | |
| 2   | 400            | 3007       | 対象の\{DB名\}が存在しません。 | |
| 3   | 500            | 9999       | 想定外のエラーが発生しました。 | 上記以外の想定外のエラーの場合 |

※エラーコードの詳細については、[エラーコード定義書](/docs/00_共通/01_エラー定義/エラーコード定義書.md)参照
