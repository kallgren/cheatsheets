(ns app.unicode)

(defn nfc [s]
  (.normalize s "NFC"))
