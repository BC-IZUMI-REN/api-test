# 【処理説明書】取り組み問題数取得API

| 更新日     | 対応者 | 内容     |
| ---------- | ------ | -------- |
| 2025/04/09 | 前田   | 新規作成 |

## 1. 概要

- 月曜日始まりで1週間毎に、指定した科目とその合計値について、ユーザーがステータス（「ばっちり」・「あとで振り返る」）を変更した演習問題数を取得するAPI。同一日に複数回、ステータスが変わっていても取り組み実績としては「１」としてカウントする。

> URL: /v1/with-auth/key-questions/exercise-count

## 2. インプット・アウトプット

### 2.1. インプット

BLS API List（swagger）の「/with-auth/key-questions/exercise-count（取り組み問題数取得API）」参照

### 2.1.1. API実行前の共通処理

- 本API実行前に共通処理により、下記の値をインプットとして保持している想定
- 共通処理：共通顧客番号をもとにユーザ基本情報を取得する。取得できなければ処理を終了する。（エラー処理.No1）

| No  | 項目名       |
| --- | ------------ |
| 1   | ユーザーID   |
| 2   | コースコード |

### 2.2. アウトプット

BLS API List（swagger）の「/with-auth/key-questions/exercise-count（取り組み問題数取得API）」参照

## 3. 処理

### 3.1. 入力チェック

下記チェックを実施し、チェック内容に該当する項目が1件でも存在した時点で処理を終了する。
（エラー処理.No2）

|  No   | チェック対象                    | チェック内容        　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　  | 備考 　　　　　　　　　　　　　    　　 |
| ----- | -------------------------------| -----------------------------------------------------------------------------------| ------------------------------------|
|   1   | インプット.targetDate           | 必須チェック                               　 　　　　　　　　　　　　　　　　　　　　　|  対象日を示す                         |
|   2   | インプット.targetDate           | 「yyyy/MM/dd」形式であるか　　　　                                              　 　　|  対象日を示す 　　　　　　　　　　　　　 |
|   3   | インプット.targetDate           | 存在する日付であるか                                                          　　 　　|  対象日を示す 　                       |
|   3   | インプット.subjects.kind        | 必須チェック                                                                   　 　　|  科目に紐づく科目の属性種類コードを示す  |
|   4   | インプット.subjects.code        | 必須チェック                                                                 　 　　  |  科目に紐づく科目の属性コードを示す      |
|   5   | インプット.startDayOfWeek       | MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY,SUNDAYのいずれかに該当するか（※1）  |  起点曜日を示す                        |

（※1）null,空文字の場合はMONDAY（デフォルト）とする。

### 3.2. 対象期間の算出

対象日から遡って、1番はじめに見つかった起点曜日の日付を算出する。手順は以下の通り。

1. インプット.targetDate（yyyy/MM/dd形式）から曜日を取得。
2. インプット.targetDateが属する週のインプット.startDayOfWeekの日付を算出し、startDateという変数に格納する。
3. 2.で算出したインプット.dayOfWeekの日付に7を足した日付を算出し、endPlusDateという変数に格納する。

### 3.3 取り組み問題数情報の取得

以下のパラメータを設定し、SQLを実行する。取得した情報はリスト形式で保存する。

| No | 設定項目          　| 設定する値                                                   |
|:--:|:-------------------|:------------------------------------------------------------|
|  1 | userId             | 2.1.1.で取得した、ユーザーID                                  |
|  2 | startDate          | 3.2.で特定した、起点曜日の日付+00:00:00  　　　　　　 　　　　  |
|  3 | endPlusDate        | 3.2.で特定した、最終日の翌日+00:00:00  　　　　　　　 　       |

※各要素の論理名はコメントアウト（-- XXX）で示す

```sql
SELECT 
    ATTRIBUTE_CONTENTS_ASSOCIATION.ATTRIBUTE_KIND AS KIND, -- 科目の属性種類コード
    ATTRIBUTE_CONTENTS_ASSOCIATION.ATTRIBUTE_CODE AS CODE, -- 科目の属性コード
    CONVERT(DATE, EXERCISE_STATUS.CREATED_AT) AS STATUS_CHANGE_DATE, -- ステータス変更日
    EXERCISE_STATUS.WRAPPING_CONTENTS_ID -- ラッピングコンテンツID
FROM T_EXERCISE_STATUS AS EXERCISE_STATUS
INNER JOIN M_C_ATTRIBUTE_CONTENTS_ASSOCIATION AS ATTRIBUTE_CONTENTS_ASSOCIATION
  ON EXERCISE_STATUS.WRAPPING_CONTENTS_ID = ATTRIBUTE_CONTENTS_ASSOCIATION.WRAPPING_CONTENTS_ID 
WHERE
    EXERCISE_STATUS.USER_ID = /*[# mb:p="userId"]*/ 1 /*[/]*/ 
    AND EXERCISE_STATUS.STATUS != 'nothing'
    AND EXERCISE_STATUS.IS_DELETED = 0 
    AND EXERCISE_STATUS.CREATED_AT >= /*[# mb:p="startDate"]*/ '2025-03-03 00:00:00' /*[/]*/ 
    AND EXERCISE_STATUS.CREATED_AT < /*[# mb:p="endPlusDate"]*/ '2025-03-10 00:00:00' /*[/]*/ 
    AND ( 
            /*[# th:each="subject: ${subjects}"]*/
            ( 
                ATTRIBUTE_CONTENTS_ASSOCIATION.ATTRIBUTE_CODE = /*[# mb:p="code_${subjectStat.index}"]*/ 'ROUTE_CLASS_OPTIONS_J00' /*[/]*/
                AND ATTRIBUTE_CONTENTS_ASSOCIATION.ATTRIBUTE_KIND = /*[# mb:p="kind_${subjectStat.index}"]*/ 'ROUTE_STUDY_CLASS_OPTIONS' /*[/]*/
            ) 
            /*[(${subjectStat.last} ? '' : 'OR')]*/
            /*[/]*/
    )
ORDER BY
    ATTRIBUTE_CONTENTS_ASSOCIATION.ATTRIBUTE_KIND ASC, -- 科目の属性種類コード
    ATTRIBUTE_CONTENTS_ASSOCIATION.ATTRIBUTE_CODE ASC, -- 科目の属性コード
    EXERCISE_STATUS.CREATED_AT ASC; -- ステータス変更日
```

### 3.4. 科目別の取り組み問題数と全科目合算値を算出

3.3. で取得した、取り組み問題数情報をもとに科目別の取り組み問題数を算出する。また、全科目合算値を算出する。手順は以下の通り。

1. startDateを基準に1週間分の曜日をキーにした初期化マップを作成する。(yyyy/MM/dd形式)
2. インプット.subjectsのリストの順に、3.3で取得の取り組み問題数情報をフィルタリングする。
3. ラッピングコンテンツIDと日付の組み合わせで重複を除外する。
4. 3.で作成した重複を除外したキーをもとに、日付ごとにユニークなラッピングコンテンツIDの件数を集計し、日付ごとの件数を計算する。
5. 日付を曜日に変換して、曜日ごとの件数を科目別のマップに追加する。0件の場合は0とカウントする。
6. 科目別の件数を加算して、全科目の取り組み問題数を曜日ごとに集計する。
7. 上記の処理をすべての科目について繰り返し、科目コードをキーとした科目別取り組み問題数のマップを作成する。
8. 全科目取り組み問題数のマップを作成する。

### 3.5. アウトプットDTOの作成

上記をもとに、以下のDTOを作成する。

| No  | 階層 | 項目名                                | 件数 | 型     | 設定値                                               　　　　　　　　　|
| --- | ---- | ------------------------------------ | ---- | ------ | -------------------------------------------------------------------- |
| 1   | 1    | 取り組み問題数結果リスト         　　　 | 1    | object | 取り組み問題数の結果を格納するオブジェクト。科目別情報と全科目情報を持つ   |
| 2   | 2    | 科目別情報                　　　　　　 | N    | List   | 科目別取り組み問題数情報のリスト                      　 　　　　　      |
| 3   | 3    | 科目の属性種類コード                   | 1    | String | 科目の属性種類コード。例: "ROUTE_STUDY_CLASS_OPTIONS"　 　　　　　      |
| 4   | 3    | 科目の属性コード　                     | 1    | String | 科目の属性コード。例: "ROUTE_CLASS_OPTIONS_J00"                        |
| 5   | 3    | 科目別取り組み問題数　　　　　　　　　　 | 7    | List 　| 曜日ごとの取り組み問題数（科目別）を格納するリスト                        |
| 6   | 4    | 曜日                                  | 1   | String  | 科目別取り組み問題数の曜日　                                           |
| 7   | 4    | 取り組み問題数（科目別）                | 1   | integer | 取り組み問題数（科目別）                                               |
| 8   | 2    | 全科目情報        　　　               | 1   | object   | 全科目取り組み問題数情報のリスト                                       |
| 9   | 3    | 全科目取り組み問題数                   | 7    | List    | 曜日ごとの取り組み問題数を格納するリスト  　　　　　                     |
| 10  | 4    | 曜日　                                | 1    | String  | 全科目取り組み問題数の曜日                                             |
| 11  | 4    | 取り組み問題数（全科目）　　　　　　　　 | 1    | integer | 曜日ごとの取り組み問題数（全科目）を格納するリスト                       |

### 3.6. レスポンス結果の返却

上記で作成したアウトプットDTOを返却する。（※）ステータスコードは「200」

## 4. エラー処理

| No | ステータスコード | エラー種別 　| メッセージ                       | 補足 |
|----|-----------------|------------|---------------------------------|------|
| 1  | 400             | 0001       | セッションの期限が切れました。     |      |
| 2  | 400             | 2000       | パラメータエラーです。            |      |

※エラーコードの詳細については、[エラーコード定義書](/docs/docs/00_共通/01_エラー定義/エラーコード定義書.md)参照
