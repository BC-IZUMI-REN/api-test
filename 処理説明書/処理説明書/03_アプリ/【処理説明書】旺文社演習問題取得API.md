# 【処理説明書】旺文社演習問題取得API

## 1. 概要

- 指定したラッピングコンテンツに紐づく旺文社演習問題を取得するAPI。  
ユーザーの加入しているプランに一致するコンテンツのみを返却する。

> URL: /v1/with-auth/key-questions/\{wrappingContentsId\}/obunsha-exercise

## 2. インプット・アウトプット

### 2.1. インプット

BLS API List（swagger）の「/with-auth/key-questions/\{wrappingContentsId\}/obunsha-exercise（旺文社演習問題取得API）」参照

### 2.1.1. API実行前の共通処理

- 本API実行前に共通処理により、下記の値をinputとして保持している想定
- 共通処理：共通顧客番号をもとにユーザ基本情報を取得する。取得できなければ処理を終了する。（エラー処理.No1）

| No  | 項目名       |
| --- | ------------ |
| 1   | ユーザーID   |
| 2   | コースコード |

### 2.2. アウトプット

BLS API List（swagger）の「/with-auth/key-questions/\{wrappingContentsId\}/obunsha-exercise（旺文社演習問題取得API）」参照

## 3. 処理

### 3.1. 入力チェック

下記チェックを実施し、チェック内容に該当する項目が1件でも存在した時点で処理を終了する。

| No | チェック対象                       | チェック内容 | エラー処理No. |
|:--:|:-----------------------------------|:-------------|---------------|
|  1 | インプット\.ラッピングコンテンツID | 必須チェック | 2             |

### 3.2. ラッピングコンテンツ閲覧可否チェック

[ラッピングコンテンツ共通処理](../00_共通/【処理説明書】ラッピングコンテンツ共通処理.md)を呼び出し、ラッピングコンテンツが閲覧不可であれば処理を終了する。（エラー処理.No2）

### 3.3. 旺文社演習問題情報の取得

以下のパラメータを設定し、SQLを実行する。

| No | 設定項目           | 設定する値                         |
|:--:|:-------------------|:-----------------------------------|
|  1 | wrappingContentsId | インプット\.ラッピングコンテンツID |

※各要素の論理名はコメントアウト（-- XXX）で示す

```sql
SELECT
    OBUNSHA_EXERCISE.TITLE              -- タイトル
    , OBUNSHA_EXERCISE.PAPER_ID         -- 試験ID
    , OBUNSHA_EXERCISE.DAIMON_ID        -- 大問ID
    , EXTERNAL_SERVICE.MANAGEMENT_ID    -- 管理ID
    , EXTERNAL_SERVICE.LOGO_IMG_NAME    -- ロゴ画像名
    , M_PLAN.CODE AS [PLAN]             -- プラン
    , MODE.MODE_CODE AS MODE            -- モード
FROM
    M_WRAPPING_CONTENTS AS W_CONTENTS 
    INNER JOIN M_KEY_QUESTION AS KEY_QUESTION 
        ON W_CONTENTS.CONTENTS_ID = KEY_QUESTION.ID 
    INNER JOIN M_OBUNSHA_EXERCISE AS OBUNSHA_EXERCISE 
        ON OBUNSHA_EXERCISE.ID = KEY_QUESTION.OBUNSHA_EXERCISE_ID 
    INNER JOIN M_EXTERNAL_SERVICE AS EXTERNAL_SERVICE 
        ON EXTERNAL_SERVICE.ID = W_CONTENTS.EXTERNAL_SERVICE_ID 
    INNER JOIN M_PLAN_CONTENTS_ASSOCIATION AS PLAN_CONTENTS 
        ON W_CONTENTS.ID = PLAN_CONTENTS.WRAPPING_CONTENTS_ID 
    INNER JOIN M_PLAN 
        ON PLAN_CONTENTS.PLAN_ID = M_PLAN.ID 
    INNER JOIN M_CONTENT_MODE AS MODE 
        ON PLAN_CONTENTS.MODE_ID = MODE.MODE_ID 
WHERE
    W_CONTENTS.ID =  /*[# mb:p="wrappingContentsId"]*/ 1 /*[/]*/
```

### 3.5. プランによる絞り込み

[コンテンツをプランで絞り込む共通処理](../00_共通/【処理説明書】コンテンツをプランで絞り込む共通処理.md)を呼び出し、  
取得した旺文社演習問題情報を、ユーザーの加入しているプランに合致するもののみに絞り込む。

### 3.6. 旺文社演習問題の件数チェック

旺文社演習問題情報の件数が0件であれば、処理を終了する（エラー処理.No4）

### 3.7. アウトプットの作成

取得した結果を以下のアウトプット形式に加工する。

| No | 階層 | 論理名       | データ形式 | 設定する値（3.5で取得した値） |
|:---|:----:|:-------------|:-----------|:------------------------------|
| 1  |   1  | タイトル     | String     | タイトル                      |
| 2  |   1  | 旺文社試験ID | String     | 旺文社試験ID                  |
| 3  |   1  | 大問ID       | String     | 大問ID                        |
| 4  |   1  | 管理ID       | String     | 管理ID                        |
| 5  |   1  | ロゴ画像名   | String     | ロゴ画像名                    |
| 6  |   1  | モード       | String     | モード                        |

### 3.8. レスポンス結果の返却

上記処理で作成したアウトプット結果に基づき、レスポンスを作成し返却する。  
（ステータスコードは「200」とする。）

## 4. エラー処理

| No | ステータスコード | エラー種別 | メッセージ                         | 補足 |
|----|------------------|------------|------------------------------------|------|
| 1  | 400              | 0001       | セッションの期限が切れました。     |      |
| 2  | 400              | 2000       | パラメータエラーです。             |      |
| 3  | 400              | 3007       | 対象のコンテンツが存在しません。   |      |
| 4  | 400              | 3007       | 利用可能な演習問題が存在しません。 |      |

※エラーコードの詳細については、[エラーコード定義書](/docs/docs/00_共通/01_エラー定義/エラーコード定義書.md)参照
