# 【処理説明書】ユーザー模試一覧取得API

| 更新日     | 対応者 | 内容     |
| ---------- | ------ | -------- |
| 2025/06/09 | 大島谷  | 新規作成 |

## 1. 概要

- ユーザーの模試情報一覧を取得するAPI。

  > URL: /v1/with-auth/users/moshi/moshi-list

## 2. インプット・アウトプット

### 2.1. インプット

BLS API List（swagger）の「/with-auth/users/moshi/moshi-list（ユーザー模試一覧取得API）」参照

#### 2.1.1. API実行前の共通処理

当API実行前に共通処理が呼び出されて、inputとして下記を保持している想定  
共通処理：共通顧客番号をもとにユーザ基本情報を取得する。取得できなければ処理を終了する。（エラー処理：No.1）

| No | 項目名               |
|----|----------------------|
|  1 | ユーザーID          |
|  2 | 共通顧客番号          |
|  3 | ゼミ会員連携済みフラグ |
|  4 | 契約メンテフラグ      |
|  5 | コースコード      |

### 2.2. アウトプット

BLS API List（swagger）の「/with-auth/users/moshi/moshi-list（ユーザー模試一覧取得API）」参照

## 3. 処理

### 3.1. ユーザーの模試情報取得

下記SQLを実行する。尚、パラメータは下記のように設定する。実行結果を《ユーザー模試情報リスト》とする。

| No | 設定項目       | 設定する値                                      |
|----|----------------|-------------------------------------------------|
| 1  | `userId`       | インプット.《ユーザーID》                       |

  ```sql
  WITH sub AS (
      SELECT
          um.MOSHI_ID,
          m.MOSHI_NAME,
          m.FISCAL_YEAR,
          m.GRADE,
          m.TIMES,
          um.TOTAL_COURSE_STANDARD_SCORE AS MOSHI_STANDARD_SCORE, -- 共通化のため、先輩側と同じ名称で取得
          amsa.ATTRIBUTE_KIND,
          amsa.ATTRIBUTE_CODE,
          amsa.AGGREGATION_SUBJECT_CODE,
          ms.SUBJECT_CODE,
          ms.SUBJECT_NAME,
          ums.SUBJECT_STANDARD_SCORE,
          ms.DISPLAY_ORDER,
          DENSE_RANK() OVER (
              PARTITION BY m.GRADE, m.TIMES
              ORDER BY m.FISCAL_YEAR DESC
          ) AS FISCAL_YEAR_RANK -- 学年、回でサマリした上で最大年度順に連番を振る
      FROM
          T_USER_MOSHI um
      INNER JOIN
          M_MOSHI m ON um.MOSHI_ID = m.ID
      INNER JOIN
          M_MOSHI_SUBJECT ms ON m.ID = ms.MOSHI_ID
      INNER JOIN
          T_USER_MOSHI_SUBJECT ums ON um.USER_ID = ums.USER_ID 
          AND um.MOSHI_ID = ums.MOSHI_ID 
          AND ms.SUBJECT_CODE = ums.SUBJECT_CODE
      INNER JOIN
          M_ATTRIBUTE_MOSHI_SUBJECT_ASSOCIATION amsa ON m.MOSHI_TYPE = amsa.MOSHI_TYPE 
          AND ms.SUBJECT_CODE = amsa.SUBJECT_CODE
      WHERE
          um.USER_ID = /*[# mb:p="userId"]*/ 2 /*[/]*/
  )
  SELECT
      MOSHI_ID,
      MOSHI_NAME,
      FISCAL_YEAR,
      GRADE,
      TIMES,
      MOSHI_STANDARD_SCORE,
      ATTRIBUTE_KIND,
      ATTRIBUTE_CODE,
      AGGREGATION_SUBJECT_CODE,
      SUBJECT_CODE,
      SUBJECT_NAME,
      SUBJECT_STANDARD_SCORE,
      DISPLAY_ORDER
  FROM
      sub
  WHERE
      FISCAL_YEAR_RANK = 1
  ORDER BY
      GRADE,
      TIMES,
      ATTRIBUTE_KIND,
      ATTRIBUTE_CODE,
      SUBJECT_CODE
  ```

### 3.2. レスポンスの編集

- [「3.1. ユーザーの模試情報取得」](#31-ユーザーの模試情報取得)で取得した情報をアウトプット用DTOにセットし、レスポンスを作成する。
  - 1件も取得できなかった場合、`"moshiInfo"`は空のリストとしてレスポンスを作成する。

  |No|階層|項目名|型|内容|
  |---|---|---|---|---|
  |1|1|moshiInfo|List|No.2～8の内容|
  |2|2|id|String|3.1.で取得した`MOSHI_ID`|
  |3|2|name|String|3.1.で取得した`MOSHI_NAME`|
  |4|2|fiscalYear|Integer|3.1.で取得した`FISCAL_YEAR`|
  |5|2|grade|Integer|3.1.で取得した`GRADE`|
  |6|2|times|String|3.1.で取得した`TIMES`|
  |7|2|standardScore|Float|3.1.で取得した`TOTAL_COURSE_STANDARD_SCORE`|
  |8|2|subjects|List|No.9～11の内容|
  |9|3|kind|String|3.1.で取得した`ATTRIBUTE_KIND`|
  |10|3|code|String|3.1.で取得した`ATTRIBUTE_CODE`|
  |11|3|moshiSubjects|List|No.12～15の内容|
  |12|4|aggregateSubjectCode|String|3.1.で取得した`AGGREGATION_SUBJECT_CODE`|
  |13|4|code|String|3.1.で取得した`SUBJECT_CODE`|
  |14|4|name|String|3.1.で取得した`SUBJECT_NAME`|
  |15|4|standardScore|Float|3.1.で取得した`SUBJECT_STANDARD_SCORE`|
  |16|4|displayOrder|Integer|3.1.で取得した`DISPLAY_ORDER`|

  ※ただし、下記のルールに基づいて処理を行う

  - 集約科目コード（`aggregateSubjectCode`）は存在しない場合、nullで返却（項目ごと返却しない）
  - 模試情報（`moshiInfo`）は学年（`grade`）、回（`times`）の昇順で処理をする
  - 科目リスト（`subjects`）は属性種類コード（`ATTRIBUTE_KIND`）、属性コード（`ATTRIBUTE_CODE`）の昇順で処理する
  - 模試科目（`moshiSubjects`）は科目コード（`SUBJECT_CODE`）の昇順で処理する
  
### 3.3. レスポンス結果の返却

レスポンスを返却し、処理を終了する。

## 4. エラー処理

| No  | ステータスコード | エラー種別 |メッセージ                           | 補足 |
| --- | -------------- | -----------| ------------------------------------ | ----- |
| 1   | 400            | 3007       | 対象の\{DB名\}が存在しません。 | |
| 2   | 500            | 9999       | 想定外のエラーが発生しました。 | 上記以外の想定外のエラーの場合 |

※エラーコードの詳細については、[エラーコード定義書](/docs/00_共通/01_エラー定義/エラーコード定義書.md)参照
