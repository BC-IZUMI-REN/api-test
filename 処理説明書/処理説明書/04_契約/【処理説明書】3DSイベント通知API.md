# 【処理説明書】3DSイベント通知API

## 1. 概要

- 3DSのiframeから呼ばれるイベント通知API。ネットムーブのイベント通知APIを呼び出し、iframe内のHTMLを返却する。

> URL: /v1/without-auth/contract/3ds-event-notification

## 2. インプット・アウトプット

### 2.1. インプット

BLS API List（swagger）の「/without-auth/contract/3ds-event-notification（3DSイベント通知API）」参照

### 2.2. アウトプット

BLS API List（swagger）の「/without-auth/contract/3ds-event-notification（3DSイベント通知API）」参照

## 3. 処理

### 3.1. 入力チェック

下記チェックを実施し、チェック内容に該当する項目が1件でも存在した時点で処理を終了する。（エラー処理.No1）

- 必須チェック

下記必須項目に対し、チェックを行う。 文字列項目はnull or 空文字チェック、それ以外の項目はnullチェックを実施する。

| No  | チェック対象        | 備考             |
| --- | ------------------ | ----------------- |
| 1   | threeDSRequestorTransID         |             |
| 2   | イベント           |                    |

### 3.2. 3DSイベント通知APIのリクエスト準備を行う

#### 3.2.1. 3DSイベント通知APIパラメータ情報を生成する

■リクエストヘッダ

| No|階層| パラメータ名   | パラメータ名称 | 必須・任意   | 編集内容          |
|---|--- | -------------- | -------------- | ------------ |------------------ |
| 1 | 1  | X-Trace-Id     | トレースID      | 必須         | UUID (UUID.randomUUID().toString()で生成) |

■リクエストボディ

| No|階層| パラメータ名   | パラメータ名称 | 必須・任意   | 編集内容          |
|---|--- | -------------- | -------------- | ------------ |------------------ |
| 1 | 1  | requestorTransId   | threeDSRequestorTransID   | 必須         | インプット.threeDSRequestorTransID  |
| 2 | 1  | event         | イベント       | 必須         | インプット.イベント   |
| 3 | 1  | param      | パラメータ         | 任意         | インプット.パラメータ |

### 3.3. 3DSイベント通知APIを呼び出す

3.2.1で生成したリクエスト情報を元に、ネットムーブ「3DSイベント通知API」を呼び出す。

``【ネットムーブリクエストサンプル】``

``
requestorTransId=b807a991-c52b-8cf7-0dc4-94ee0a54d0ba&param=YXNkZmdoamtscXdlcnR5dWlvenhjdmJubSwxMjM0NTY3ODkwYWR3YVs6Og%3D%3D&event=3DSMethodFinished
``

### 3.4. 3DSイベント通知APIから返却されたHTMLをレスポンスに設定する

``【ネットムーブレスポンスサンプル】``

```html
<body>
    <input type="hidden" id="threeDsEvent" th:value="${threeDsEvent}">
    <input type="hidden" id="jutyuCd" th:value="${jutyuCd}">
    <input type="hidden" id="checkCd" th:value="${checkCd}">
    <script>
        'use strict';

        document.addEventListener('DOMContentLoaded', () => {
            window.parent.postMessage({
                three_ds_event: document.getElementById('threeDsEvent').value,
                jutyu_cd: document.getElementById('jutyuCd').value,
                check_cd: document.getElementById('checkCd').value,
            }, '*')
        });
    </script>
</body>
```

※ステータスコード「200」でレスポンスが返却された場合はレスポンスを編集、それ以外の場合はステータスコード「500」で返却、処理を終了する（エラー処理No2）

#### 3.4.1. DSイベント通知API_3DSイベント一覧

レスポンスHTML内のpostMessage.three_ds_eventに設定される内容は以下となる。

| three_ds_event | 内容                  | 備考                                                                     |
|--------| --------------------- | ------------------------------------------------------------------------------ |
|   3DS_DO_AUTH   | 3DS認証開始通知        | 3DS認証APIに進める |
|   3DS_AUTH_RESULT_READY   | 3DS認証結果要求可能通知        | 決済APIに進める |
|   3DS_ERROR   | 3DSイベント通知エラー        | 認証・決済処理続行不可 |
|   3DS_NO_EVENT   | イベント通知なし        | ハンドルする必要なし |

### 3.5. レスポンス結果の返却

上記処理で作成したアウトプット結果を返却する。
・ネットムーブの処理結果がステータスコード「200」の場合、全てステータスコード「200」で返却

## 4. エラー処理

| No  | ステータスコード | エラー種別 |メッセージ                           | 補足 |
| --- | ---------------- | -------- | ------------------------------------ | ----- |
| 1   | 400              | - | - | |
| 2   | 500              | - | - | |
