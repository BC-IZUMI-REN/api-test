# セルフトーク取得API

## 1. 概要

本APIはラッピングコンテンツIDに紐づくセルフトーク問題を取得するAPIである。

> URL: /v1/key-questions/\{wrappingContentsId\}/self-talk

## 2. インプット・アウトプット

### 2.1. インプット

なし（URLクエリパラメータのwrappingContentsIdを使用する）

### 2.2. アウトプット

```json
{
    "selfTalk": [
        {
            "talkMessageSetId": "SE_XX01E00002001_1",
            "talkMessages": [
                {
                    "selfTalkMessageId": "SE_XX01E00002000",
                    "speaker": {
                        "id": "ROUTE_TEACHER_SELECTION_02",
                        "name": "相田先生",
                        "image": "aida.png"
                    },
                    "message": "それでは大問1(1)を振り返ってみよう！",
                    "hint": "受け身",
                    "answerLanguage": "ja-JP",
                    "selectOptions": [
                        {
                            "answerResponseId": "SE_XX01E00002001_01",
                            "answerPattern": "読まれてきた",
                            "reply": "完璧だね！",
                            "speaker": {
                                "id": "ROUTE_TEACHER_SELECTION_02",
                                "name": "相田先生",
                                "image": "aida.png"
                            },
                            "perspective": "読まれてきたまたは長い間読まれてきたまたは長い間～されてきた",
                            "rank": 1
                        }
                    ]
                }
            ]
        }
    ],
    "mode": "USEABLE",
    "isSelectOptionsHidden": false
}
```

## 3. 処理

### 3.1. ラッピングコンテンツフィルタの実行

[コースコード、期限チェック](../00_共通/【処理説明書】ラッピングコンテンツ共通処理.md#2-コースコード期限チェック)を呼び出し、ユーザーのコースコードと一致するか・ラッピングコンテンツが閲覧期限内か判定する。
ロジックに渡す引数として、contentsKindにはkey-questionを指定し、その他の引数はAPIのインプットから取得する。

### 3.2. 対象となる会話セットIDリストと選択肢非表示フラグの取得

以下のSQLを実行し、会話セットIDリストと選択肢非表示フラグを取得する。

```sql
SELECT 
    W_CONTENTS.ID,
    MESSAGE_SET.ID, 
    M_PLAN.CODE,
    M_CONTENT_MODE.MODE_CODE,
    SELF_TALK.IS_SELECT_OPTIONS_HIDDEN
FROM M_WRAPPING_CONTENTS AS W_CONTENTS
    INNER JOIN M_KEY_QUESTION AS KEY_QUESTION ON W_CONTENTS.CONTENTS_ID = KEY_QUESTION.ID
    INNER JOIN M_SELF_TALK AS SELF_TALK ON KEY_QUESTION.SELF_TALK_ID = SELF_TALK.ID
    INNER JOIN M_TALK_MESSAGE_SET AS MESSAGE_SET ON SELF_TALK.ID = MESSAGE_SET.SELF_TALK_ID
    INNER JOIN M_PLAN_CONTENTS_ASSOCIATION AS PLAN_CONTENTS ON W_CONTENTS.ID = PLAN_CONTENTS.WRAPPING_CONTENTS_ID
    INNER JOIN M_PLAN ON PLAN_CONTENTS.PLAN_ID = M_PLAN.ID
    INNER JOIN M_CONTENT_MODE ON PLAN_CONTENTS.MODE_ID = M_CONTENT_MODE.MODE_ID
WHERE
    W_CONTENTS.ID = /** 《インプット.wrappingContentsId》 */
ORDER BY MESSAGE_SET.MESSAGE_ORDER ASC
```

### 3.3. プランモードによる絞り込み

3.2で取得した会話セットIDリストに対して、[コンテンツをプランで絞り込む共通処理](../00_共通/【処理説明書】コンテンツをプランで絞り込む共通処理.md)を行い、ユーザーの加入しているプランに合致する会話セットに絞り込む。

### 3.4. 絞り込み後の会話セットIDリスト件数の確認

3.3で絞り込んだ会話セットIDリストの件数が0件の場合、処理を終了する（エラー処理.No1）。

### 3.5. 会話セットIDリストの再絞り込み

3.2で取得した会話セットIDリストを、「3.3で絞り込んだ先頭の会話セットのプラン」と一致するプランを持つもののみとなるように絞り込む。  

#### 【補足】

3.2で取得した会話セットリストは、以下のようにプラン違いの同一会話セットが複数取得されることになる。

| MESSAGE_SET_ID     | PLAN | MODE    |
|:-------------------|:-----|:--------|
| SE_XX01E00000001_1 | A01  | USEABLE |
| SE_XX01E00000001_1 | A02  | TRIAL   |
| SE_XX01E00000001_1 | FREE | MUSTPAY |
| SE_XX01E00000001_2 | A01  | USEABLE |
| SE_XX01E00000001_2 | A02  | TRIAL   |
| SE_XX01E00000001_2 | FREE | MUSTPAY |
| SE_XX01E00000001_3 | A01  | USEABLE |
| SE_XX01E00000001_3 | A02  | TRIAL   |
| SE_XX01E00000001_3 | FREE | MUSTPAY |

本来取得したいのは会話セットIDが`SE_XX01E00000001_1`、`SE_XX01E00000001_2`、`SE_XX01E00000001_3`の1レコードずつであり、  
それらは「ユーザーの持つプランと同じプランを持ち、かつ最も優先度の高いモードを持つ」必要がある。  

ここで、「ユーザーの持つプランと同じプランを持ち、かつ最も優先度の高いモードを持つ」という条件は、  
3.3で絞り込んだコンテンツにも合致する。ただし、3.3で利用する共通処理ではコンテンツを1つに絞り込むという仕様のため、  
絞り込み結果は以下のようになり、必要な結果の一部しか取得できない（ユーザーが`A01`、`A02`、`FREE`のプランを持つ前提）。

| MESSAGE_SET_ID     | PLAN | MODE    |
|:-------------------|:-----|:--------|
| SE_XX01E00000001_1 | A01  | USEABLE |

そこで、上記のプラン（`A01`）で3.2で取得した会話セットリストを再度絞り込むことで、以下のように意図した結果を得る。

| MESSAGE_SET_ID     | PLAN | MODE    |
|:-------------------|:-----|:--------|
| SE_XX01E00000001_1 | A01  | USEABLE |
| SE_XX01E00000001_2 | A01  | USEABLE |
| SE_XX01E00000001_3 | A01  | USEABLE |

### 3.6. 会話セットリストの作成と設定

- 本処理では```selfTalk```にセットする要素を作成し、追加する。
- 《3.5で取得した会話セットIDリスト》の要素数だけ、以降の処理（3.6.x）を繰り返す。

```json
{
    "selfTalk": [
        // 以下、本処理で作成する要素
        {
            "talkMessageSetId": "string",
            "talkMessages": []
        }
    ]
}
```

#### 3.6.1. セルフトークメッセージIDの設定

会話セットのうち、セルフトークメッセージIDを設定する。

```json
{
    "talkMessageSetId": "現ループ処理における会話セットID",
    "talkMessages": []
}
```

#### 3.6.2. 非応答文リストの取得

```text
非応答文とは：セルフトークにて、ユーザーからの回答に対する返答として使用しないメッセージを指します。

【具体例】
先生「この問題の答えは何になると思いますか？」 = 非応答文
⇒ユーザー「分からないです」
⇒先生「そうだね、じゃあ順番に考えてみよう！」 = 応答文
```

以下のSQLを実行し、非応答文リストを取得する。

```sql
SELECT
    TALK_MESSAGE.ID,
    TALK_MESSAGE.TALK_MESSAGE_SET_ID,
    TALK_MESSAGE.KIND_CODE,
    TALK_MESSAGE.SPEAKER_ID,
    TALK_MESSAGE.MESSAGE,
    TALK_MESSAGE.TALK_ORDER,
    TALK_MESSAGE.HINT,
    TALK_MESSAGE.ANSWER_LANGUAGE
FROM
    M_TALK_MESSAGE AS TALK_MESSAGE
LEFT JOIN M_ANSWER_RESPONSE AS ANSWER ON TALK_MESSAGE.ID = ANSWER.REPLY_MESSAGE_ID
WHERE 
    TALK_MESSAGE.TALK_MESSAGE_SET_ID = /** 《3.2で取得した会話セットID》 */
    AND ANSWER.REPLY_MESSAGE_ID IS NULL
```

#### 3.6.3. トークメッセージリストの作成

- 本処理では```talkMessages```にセットする要素を作成し、追加する。
- 《3.6.2で取得した非応答文リスト》の要素数だけ、以降の処理（3.6.3.x）を繰り返す。

```json
{
    "talkMessages": [
        // 以下、本処理で作成する要素
        {
            "selfTalkMessageId": "string",
            "speaker": {
                "id": "string",
                "name": "string",
                "image": "string"
            },
            "message": "string",
            "hint": "string",
            "answerLanguage": "string",
            "selectOptions": []
        }
    ]
}
```

##### 3.6.3.1. 話者情報の取得

《現ループ処理における非応答文.KIND_CODE》の値に応じて、処理を分岐する。

- KIND_CODEに値がない（空文字またはnull）場合
  - 以下のSQL実行結果を話者情報として取得する。

```SQL
SELECT
    ID,
    NAME,
    IMAGE
FROM
    M_SPEAKER
WHERE 
    ID = /** 《現ループ処理における非応答文.SPEAKER_ID》 */
```

- KIND_CODEに値がある場合
  - 以下のSQL実行結果を話者情報として取得する。

```SQL
SELECT
    ID,
    NAME,
    IMAGE
FROM
    M_SPEAKER AS SPEAKER
    INNER JOIN T_USER_ATTRIBUTE AS T_ATTRIBUTE ON T_ATTRIBUTE.ATTRIBUTE_CODE = SPEAKER.ID
WHERE 
    T_ATTRIBUTE.USER_ID = /** 《インプット.userId》（※） */
    AND T_ATTRIBUTE.ATTRIBUTE_KIND = /** 《現ループ処理における非応答文.KIND_CODE》 */
```

（※）セッション.認証IDをもとに、T_USER_BASIC_INFOから取得した値

##### 3.6.3.2. メッセージ情報の作成

《現ループ処理における非応答文.MESSAGE》を以下の対応に基づき、文字列置換を行う。

| 置換対象文字列 | 置換後の文字列           |
| -------------- | ------------------------ |
| %USERNAME%     | インプット.nickname（※） |

（※）セッション.認証IDをもとに、T_USER_BASIC_INFOから取得した値

##### 3.6.3.3. 応答観点以外の要素の設定

3.6.3.1, 3.6.3.2で取得した値をもとに、ユーザーの応答文の言語（```answerLanguage```）、応答観点（```selectOptions```）以外の要素の値を設定する。

```json
{
    "talkMessages": [
        // 以下、本処理で作成する要素
        {
            "selfTalkMessageId": "《現ループ処理における非応答文.ID》",
            "speaker": {
                "id": "《3.6.3.1の取得結果.ID》",
                "name": "《3.6.3.1の取得結果.NAME》",
                "image": "《3.6.3.1の取得結果.IMAGE》"
            },
            "message": "《3.6.3.2で作成した値》",
            "hint": "《現ループ処理における非応答文.HINT》",
            "answerLanguage": "",
            "selectOptions": []
        }
    ]
}
```

##### 3.6.3.4. 応答観点の作成

本処理では応答観点（```selectOptions```）にセットする要素を作成し、追加する。

```json
{
    "selectOptions": [
        {
            "answerResponseId": "string",
            "answerPattern": "string",
            "reply": "string",
            "speaker": {
                "id": "string",
                "name": "string",
                "image": "string"
            },
            "perspective": "string",
            "rank": "string"
        }
    ]
}
```

###### 3.6.3.4.1. 応答文リストの取得

以下のSQLを実行し、応答文リストを取得する。
ただし、取得結果が空の場合は、処理（3.6.3.4）を終了する。

```SQL
SELECT
    M_TALK_MESSAGE.ID AS TALK_MESSAGE_ID,
    M_TALK_MESSAGE.MESSAGE,
    M_TALK_MESSAGE.KIND_CODE AS MESSAGE_KIND_CODE,
    M_TALK_MESSAGE.SPEAKER_ID AS MESSAGE_SPEAKER_ID,
    M_TALK_MESSAGE.ANSWER_LANGUAGE,
    REPLY_MESSAGE.ID AS ANSWER_RESPONSE_ID,
    ANSWER.ANSWER_PATTERN,
    REPLY_MESSAGE.MESSAGE AS REPLY,
    REPLY_MESSAGE.KIND_CODE AS REPLY_KIND_CODE,
    REPLY_MESSAGE.SPEAKER_ID AS REPLY_SPEAKER_ID,
    ANSWER.ANSWER_PERSPECTIVE,
    ANSWER.RANK
FROM M_TALK_MESSAGE
    INNER JOIN M_ANSWER_RESPONSE AS ANSWER ON ANSWER.TARGET_MESSAGE_ID = M_TALK_MESSAGE.ID
    INNER JOIN M_RESPONSE_MESSAGE AS REPLY_MESSAGE ON ANSWER.REPLY_MESSAGE_ID = REPLY_MESSAGE.ID
WHERE M_TALK_MESSAGE.ID = /** 《現ループ処理における非応答文.ID》 */
ORDER BY RANK ASC
```

###### 3.6.3.4.2. 話者情報の取得

- 《3.6.3.4.1の取得結果》の0番目の要素を用いて、話者情報を取得する。
- 取得は処理「3.6.3.1. 話者情報の取得」と同様のプロセスで実施する。
  - KIND_CODE：《3.6.3.4.1の0番目の要素》.REPLY_KIND_CODEを使用
  - SPEAKER_ID：《3.6.3.4.1の0番目の要素》.REPLY_SPEAKER_IDを使用

###### 3.6.3.4.3. 応答観点要素の追加

《3.6.3.4.1で取得した応答文リスト》を用いて、下記の繰り返し処理を実施する。

- ➀応答観点の各要素の初期化
  - 下記に従い、応答観点の各要素を初期化する。

```json
{
    "answerResponseId": "《現ループ処理における応答文.ANSWER_RESPONSE_ID》",
    "answerPattern": "《現ループ処理における応答文.ANSWER_PATTERN》",
    "reply": "《現ループ処理における応答文.REPLYの置換文字列》（※）",
    "speaker": {
        "id": "《3.6.3.4.2で取得した話者情報.ID》",
        "name": "《3.6.3.4.2で取得した話者情報.NAME》",
        "image": "《3.6.3.4.2で取得した話者情報.IMAGE》"
    },
    "perspective": "《現ループ処理における応答文.ANSWER_PERSPECTIVE》",
    "rank": "《現ループ処理における応答文.RANK》"
}
```

（※）置換は処理「3.6.3.2. メッセージ情報の作成」と同様のプロセスで実施。

- ➁応答観点リストへの追加
  - ➀で作成した要素を、応答観点（```selectOptions```）の要素として追加する。
  - 次の繰り返し処理（3.6.3.4.3の➀）に進む。

##### 3.6.3.5. ユーザーの応答文の言語の設定

3.6.3.4で作成したselectOptionsが空でない場合、ユーザーの応答文の言語（```answerLanguage```）を設定する

```json
{
    "talkMessages": [
        // 以下、本処理で作成する要素
        {
            "selfTalkMessageId": "《現ループ処理における非応答文.ID》",
            "speaker": {
                "id": "《3.6.3.1の取得結果.ID》",
                "name": "《3.6.3.1の取得結果.NAME》",
                "image": "《3.6.3.1の取得結果.IMAGE》"
            },
            "message": "《3.6.3.2で作成した値》",
            "hint": "《現ループ処理における非応答文.HINT》",
            "answerLanguage": "《現ループ処理における非応答文.ANSWER_LANGUAGE》",
            "selectOptions": [...]
        }
    ]
}
```

##### 3.6.3.6. トークメッセージリストへの追加

- 3.6.3.1～3.6.3.4で作成した要素をトークメッセージ（```talkMessages```）の要素として追加する。
- 次の繰り返し処理（3.6.3.1）に進む。

#### 3.7.4. 会話セットリストへの追加

- 3.6.1～3.6.3で作成した要素を会話セット（```selfTalk```）の要素として追加する。
- 次の繰り返し処理（3.3.1）に進む。

### 3.8. モードと選択肢非表示フラグの設定

- 3.7.4で追加した会話セットの先頭の要素のモードの値、選択肢非表示フラグの値を、それぞれモード（```mode```）、選択肢非表示フラグ（```isSelectOptionHidden```）の要素として設定する。
（各会話セットは同一ラッピングコンテンツ・同一プランに紐づき、どの要素もモードの値は同じため。）

### 3.9. レスポンス結果の返却

上記処理で作成したアウトプット結果を返却する。
（※）ステータスコードは「200」

## 4. エラー処理

| No  | ステータスコード | エラーコード | メッセージ                           |
| --- | ---------------- | ----------- | ------------------------------------ |
| 1   | 400              | 3008        | 対象が存在しません。                 |
