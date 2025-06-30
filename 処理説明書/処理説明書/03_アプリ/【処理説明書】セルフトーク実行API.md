# セルフトーク実行API

## 1. 概要

本APIはセルフトーク機能を実行し、ユーザーの音声入力に対して適切な応答を生成するAPIである。

> URL: /v1/key-questions/\{wrappingContentsId\}/self-talk

## 2. インプット・アウトプット

### 2.1. インプット

```json
{
  "uniqueId" : "gahjkg98",
  "selfTalkMessageId" : "SE_XX01E00002000",
  "targetText" : "分かりません"
}
```

### 2.2. アウトプット

```json
{
  "displayMessage": "完璧だね！",
  "speaker": {
    "id": "ROUTE_TEACHER_SELECTION_02",
    "name": "相田先生",
    "image": "aida.png"
  }
}
```

## 3. 処理

### 3.1. 入力値のバリデーションチェック

URLのクエリパラメータ及び、インプット項目に対して、以下のバリデーションチェックを順に実施する。
チェック内容に該当する項目が1件でも存在した時点で処理を終了する。（エラー処理.No1）

| No  | チェック対象       | チェック内容           |
| --- | ------------------ | ---------------------- |
| 1   | wrappingContentsId | 空文字またはnullである |
| 2   | selfTalkMessageId  | 空文字またはnullである |
| 3   | uniqueId           | 空文字またはnullである |

### 3.2. 対象となる演習問題の取得

#### 3.2.1 ラッピングコンテンツフィルタの実行

[コースコード、期限チェック](../00_共通/【処理説明書】ラッピングコンテンツ共通処理.md#2-コースコード期限チェック)を呼び出し、ユーザーのコースコードと一致するか・ラッピングコンテンツが閲覧期限内か判定する。
ロジックに渡す引数として、contentsKindにはkey-questionを指定し、その他の引数はAPIのインプットから取得する。

#### 3.2.2 演習問題の取得

以下のSQLを実行し、結果に応じて処理を分岐する。

- 取得結果が0件の場合
  - 処理を終了する。（エラー処理.No2）

- 取得結果が1件以上の場合
  - 取得結果のうち、0番目を対象演習問題として設定する。

```SQL
SELECT
    EXERCISE.ID,
    EXERCISE.TITLE,
    EXERCISE.DETAIL,
    EXERCISE.PROBLEM,
    EXERCISE.FIRST_QUESTION_IMG_NAME,
    EXERCISE.SECOND_QUESTION_IMG_NAME,
    EXERCISE.THIRD_QUESTION_IMG_NAME,
    EXERCISE.FIRST_ANSWER_IMG_NAME,
    EXERCISE.SECOND_ANSWER_IMG_NAME,
    EXERCISE.THIRD_ANSWER_IMG_NAME,
    EXERCISE.IMG_VERSION
FROM M_WRAPPING_CONTENTS AS W_CONTENTS
    INNER JOIN M_KEY_QUESTION AS KEY_QUESTION ON W_CONTENTS.CONTENTS_ID = KEY_QUESTION.ID
    INNER JOIN M_EXERCISE AS EXERCISE ON EXERCISE.ID = KEY_QUESTION.EXERCISE_ID
WHERE W_CONTENTS.ID = /** 《インプット.wrappingContentsId》 */
```

### 3.3. 対象となる解答候補の取得

以下のSQLを実行し、結果に応じて処理を分岐する。

- 取得結果が0件の場合
  - 処理を終了する。（エラー処理.No2）

- 取得結果が1件以上の場合
  - 次の処理に進む。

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
    INNER JOIN M_TALK_MESSAGE AS REPLY_MESSAGE ON ANSWER.REPLY_MESSAGE_ID = REPLY_MESSAGE.ID
WHERE M_TALK_MESSAGE.ID = /** 《インプット.selfTalkMessageId》 */
ORDER BY RANK ASC
```

### 3.4. 解答候補となる話者情報の取得

《3.3で取得した解答候補リストの0番目.REPLY_KIND_CODE》の値に応じて、処理を分岐する。

- REPLY_KIND_CODEに値がない（空文字またはnull）場合
  - 以下のSQL実行結果を話者情報として取得する。

```SQL
SELECT
    ID,
    NAME,
    IMAGE
FROM
    M_SPEAKER
WHERE 
    ID = /** 《3.3で取得した解答候補リストの0番目.REPLY_SPEAKER_ID》 */
```

- REPLY_KIND_CODEに値がある場合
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
    AND
    T_ATTRIBUTE.ATTRIBUTE_KIND = /** 《3.3で取得した解答候補リストの0番目.REPLY_KIND_CODE》 */
```

（※）セッション.認証IDをもとに、T_USER_BASIC_INFOから取得した値

## 3.5. デフォルトメッセージの設定

### 3.5.1. デフォルトメッセージの取得

以下の手順でデフォルトメッセージを取得する。

1. 《3.3で取得した解答候補リスト》のうち、《3.3で取得した解答候補リストのサイズ - 1》番目に該当する要素を取得する。
2. 《取得した要素.REPLY》をデフォルトメッセージとして取得する。

### 3.5.2. メッセージの書き換え

《3.5.1で取得したデフォルトメッセージ》を以下の対応に基づき、文字列置換を行う。

| 置換対象文字列 | 置換後の文字列           |
| -------------- | ------------------------ |
| %USERNAME%     | インプット.nickname（※） |

（※）セッション.認証IDをもとに、T_USER_BASIC_INFOから取得した値

## 3.6. アウトプットの作成と返却

### 3.6.1. 話者情報の設定

《アウトプット.speaker》に話者情報を設定する。

```json
{
  "displayMessage": "string",
  "speaker": {
    "id": "《3.4で取得した話者情報》.ID",
    "name": "《3.4で取得した話者情報》.NAME",
    "image": "《3.4で取得した話者情報》.IMAGE"
  }
}
```

### 3.6.2. 音声認識テキストの空文字・nullチェック

《インプット.targetText》の値が空文字またはnullの場合、《アウトプット.displayMessage》を設定し、レスポンス結果として返却する。

```json
{
  "displayMessage": "《3.5で設定したデフォルトメッセージ》",
  "speaker": {
    "id": "《3.4で取得した話者情報》.ID",
    "name": "《3.4で取得した話者情報》.NAME",
    "image": "《3.4で取得した話者情報》.IMAGE"
  }
}
```

### 3.6.3. GPTの実行

- システムプロンプトとユーザープロンプトを準備
- システムプロンプト内の言語指定の文字列を、《3.3 対象となる解答候補の取得》（```ANSWER_LANGUAGE```）で取得した言語をもとに導出した言語名（JapaneseもしくはEnglish）で置換する
- 問題文・質問、解答候補、ユーザーの音声認識テキスト（《インプット.targetText》）を含むメッセージを作成
- GPTを呼び出し、結果を取得

### 3.6.4. GPTの実行結果の解析

- 《3.6.3の出力結果》から最適な解答番号を抽出
- 解答番号に基づいて適切な応答メッセージを選択

### 3.6.5. セルフトークログの挿入

以下のSQLを実行し、セルフトークのログ結果を挿入する。

```SQL
INSERT INTO T_SELF_TALK_LOG
    (
    USER_ID,
    WRAPPING_CONTENTS_ID,
    SELF_TALK_MESSAGE_ID,
    UNIQUE_ID,
    SPEECH_RECOGNITION_TEXT,
    GPT_FULL_RESPONSE,
    GPT_ANSWER_NUMBER_ANALYSIS,
    GPT_ADVICE_REASON
    )
OUTPUT
    INSERTED.SELF_TALK_LOG_ID
VALUES
    (
        /** 《インプット.userId》 */,
        /** 《インプット.wrappingContentsId》 */,
        /** 《インプット.selfTalkMessageId》 */,
        /** 《インプット.uniqueId》 */,
        /** 《インプット.targetText》 */,
        /** 《3.6.3の応答結果》 */,
        /** 《3.6.4の解析結果（最適な解答番号）》 */,
        /** Null */
    );
```

### 3.6.6. 表示メッセージの設定

#### 3.6.6.1. 設定する表示メッセージの決定

《3.6.4の解析結果（最適な解答番号）》と《3.3の解答候補リストの件数》を比較し、結果に応じて設定する表示メッセージを確定する。

- 《3.6.4の解析結果（最適な解答番号）》 > 《3.3の解答候補リストの件数》の場合
  - 《3.3の解答候補リスト》のうち、《リストサイズ-1》番目を表示メッセージとして確定する。

- 上記以外の場合
  - 《3.3の解答候補リスト》のうち、《3.6.4の解析結果（最適な解答番号）-1》番目を表示メッセージとして確定する。

#### 3.6.6.2. 表示メッセージの置換処理

「3.5.2. メッセージの書き換え」と同様の処理を実施する。

```json
{
  "displayMessage": "《上記処理により作成した値》",
  "speaker": {
    "id": "《3.4で取得した話者情報》.ID",
    "name": "《3.4で取得した話者情報》.NAME",
    "image": "《3.4で取得した話者情報》.IMAGE"
  }
}
```

### 3.6.6. レスポンス結果の返却

上記処理で作成したアウトプット結果を返却する。
（※）ステータスコードは「200」

## 4. エラー処理

| No  | ステータスコード | エラーコード | メッセージ                           |
| --- | ---------------- | ----------- | ------------------------------------ |
| 1   | 400              | 2000        | バリデーション内容に応じたメッセージ  |
| 2   | 400              | 3008        | 対象が存在しません。                 |
