# 【処理説明書】先輩模試一覧取得API

| 更新日     | 対応者 | 内容     |
| ---------- | ------ | -------- |
| 2025/06/04 | 大島谷  | 新規作成 |

## 1. 概要

- ユーザに紐づく先輩の模試情報一覧を取得するAPI

    > URL: /v1/with-auth/senior/moshi-list

## 2. インプット・アウトプット

### 2.1. インプット

BLS API List（swagger）の「/with-auth/senior/moshi-list（先輩模試一覧取得API）」参照

#### 2.1.1. API実行前の共通処理

当API実行前に共通処理が呼び出されて、inputとして下記を保持している想定  
共通処理：共通顧客番号をもとにユーザ基本情報を取得する。取得できなければ処理を終了する。（エラー処理：No.1）

| No | 項目名               |
|----|----------------------|
|  1 | ユーザーID            |
|  2 | 共通顧客番号          |
|  3 | ゼミ会員連携済みフラグ |
|  4 | 契約メンテフラグ      |
|  5 | コースコード      |

### 2.2. アウトプット

BLS API List（swagger）の「/with-auth/senior/moshi-list（先輩模試一覧取得API）」参照

## 3. 処理

### 3.1. ユーザに紐づく先輩の取得

- インプット.《ユーザID》から対応する《先輩ID》を取得。尚、パラメータは下記のように設定する。

  |No|設定項目|設定する値|
  |---|---|---|
  |1|`userId`|インプット.《ユーザID》|

  ```sql
  SELECT
      usa.SENIOR_ID
  FROM
      T_USER_SENIOR_ASSOCIATION AS usa
  INNER JOIN
      M_SENIOR AS s
      ON s.ID = usa.SENIOR_ID
  WHERE
      usa.USER_ID = /*[# mb:p="userId"]*/ 1 /*[/]*/
      AND
      s.IS_DELETED = 0
  ;
  ```

- 取得件数が0件だった場合、処理を終了する。（エラー処理：No.2、{0}="ユーザ・先輩紐付情報"、{1}="取得"とする）

### 3.2. 先輩の模試情報の取得

- 《先輩ID》から模試情報を取得。尚、パラメータは下記のように設定する。

  |No|設定項目|設定する値|
  |---|---|---|
  |1|`seniorId`|3.1.で取得した《先輩ID》|

  ```sql
  SELECT
      sm.GRADE,
      sm.TIMES,
      sm.MOSHI_STANDARD_SCORE,
      sms.SUBJECT_CODE,
      sms.SUBJECT_STANDARD_SCORE,
      amsa.AGGREGATION_SUBJECT_CODE,
      amsa.ATTRIBUTE_KIND,
      amsa.ATTRIBUTE_CODE
  FROM
      M_SENIOR_MOSHI AS sm
  INNER JOIN
      M_SENIOR_MOSHI_SUBJECT AS sms
      ON sm.SENIOR_ID = sms.SENIOR_ID
      AND sm.GRADE = sms.GRADE
      AND sm.TIMES = sms.TIMES
  INNER JOIN
      M_ATTRIBUTE_MOSHI_SUBJECT_ASSOCIATION AS amsa
      ON sms.SUBJECT_CODE = amsa.SUBJECT_CODE
      AND sm.MOSHI_TYPE = amsa.MOSHI_TYPE
  WHERE
      sm.SENIOR_ID = /*[# mb:p="seniorId"]*/ 1 /*[/]*/
  ORDER BY
      sm.GRADE,
      sm.TIMES,
      amsa.ATTRIBUTE_KIND,
      amsa.ATTRIBUTE_CODE,
      sms.SUBJECT_CODE
  ;
  ```

### 3.3. レスポンスの編集

3.2.で取得した情報を以下の手順でレスポンスに変換する

#### 3.3.1. データの集約

1. 先輩模試情報がなかった場合
    - 1レコードも取得できなかった場合、下記をレスポンスに設定し、処理を終了する。

    ```json
    {
        "resultCommon": {
            "processingTime": "yyyyMMddHHmmss"
        },
        "moshiInfo": []
    }
    ```

1. 模試単位での集約
    - `GRADE`（学年）と`TIMES`（回）の組み合わせで模試をグループ化
    - 各グループの`MOSHI_STANDARD_SCORE`（模試偏差値）を設定

1. 科目情報の集約
    - SQLで取得した属性種類（`ATTRIBUTE_KIND`）と属性コード（`ATTRIBUTE_CODE`）の組み合わせごとに科目をグループ化
    - グループ化した科目に対して、3.2.のSQLで取得した、
        - `SUBJECT_CODE`（科目コード）
        - `SUBJECT_STANDARD_SCORE`（科目偏差値）
        - `AGGREGATION_SUBJECT_CODE`（集約科目コード）  
    を設定

#### 3.3.2. レスポンス項目の設定

|No|階層|項目名|型|設定内容|必須|
|---|---|---|---|---|---|
|1|1|moshiInfo|List|3.2.のSQLで取得した模試情報をグループ化したリスト|○|
|2|2|grade|Int|3.2.のSQLで取得した`M_SENIOR_MOSHI.GRADE`の値|○|
|3|2|times|String|3.2.のSQLで取得した`M_SENIOR_MOSHI.TIMES`の値|○|
|4|2|standardScore|Float|3.2.のSQLで取得した`M_SENIOR_MOSHI.MOSHI_STANDARD_SCORE`の値|○|
|5|2|subjects|List|3.2.のSQLで取得した科目情報を属性でグループ化したリスト|○|
|6|3|kind|String|3.2.のSQLで取得した`M_ATTRIBUTE_MOSHI_SUBJECT_ASSOCIATION.ATTRIBUTE_KIND`の値|○|
|7|3|code|String|3.2.のSQLで取得した`M_ATTRIBUTE_MOSHI_SUBJECT_ASSOCIATION.ATTRIBUTE_CODE`の値|○|
|8|3|moshiSubjects|List|3.2.のSQLで取得した科目情報のリスト|○|
|9|4|aggregateSubjectCode|String|3.2.のSQLで取得した`M_ATTRIBUTE_MOSHI_SUBJECT_ASSOCIATION.AGGREGATION_SUBJECT_CODE`の値|-|
|10|4|code|String|3.2.のSQLで取得した`M_SENIOR_MOSHI_SUBJECT.SUBJECT_CODE`の値|○|
|11|4|standardScore|Float|3.2.のSQLで取得した`M_SENIOR_MOSHI_SUBJECT.SUBJECT_STANDARD_SCORE`の値|○|

※ただし、下記のルールに基づいて処理を行う

- 集約科目コード（`aggregateSubjectCode`）は存在しない場合、nullで返却（項目ごと返却しない）
- 模試情報（`moshiInfo`）は学年（`grade`）、回（`times`）の昇順で処理をする
- 科目リスト（`subjects`）は属性種類コード（`ATTRIBUTE_KIND`）、属性コード（`ATTRIBUTE_CODE`）の昇順で処理する
- 模試科目（`moshiSubjects`）は科目コード（`SUBJECT_CODE`）の昇順で処理する

### 3.4. レスポンス結果の返却

レスポンスを返却し、処理を終了する。

## 4. エラー処理

| No  | ステータスコード | エラー種別 |メッセージ                           | 補足 |
| --- | -------------- | -----------| ------------------------------------ | ----- |
| 1   | 400            | 3007       | 対象の\{DB名\}が存在しません。 | |
| 2   | 500            | 5504       | {0}の{1}に失敗しました。 | |
| 3   | 500            | 9999       | 想定外のエラーが発生しました。 | 上記以外の想定外のエラーの場合 |

※エラーコードの詳細については、[エラーコード定義書](/docs/00_共通/01_エラー定義/エラーコード定義書.md)参照
