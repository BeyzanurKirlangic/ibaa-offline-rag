# 🏛️ İBAA - İlkadım Belediyesi Akıllı Asistanı

> %100 Offline çalışan, yapay zekâ destekli RAG (Retrieval-Augmented Generation) masaüstü uygulaması.

---

# 📌 Proje Hakkında

İBAA (İlkadım Belediyesi Akıllı Asistanı), kurum içerisinde bulunan PDF tabanlı dokümanlardan bilgi alarak kullanıcıların doğal dilde sordukları sorulara kaynak göstererek cevap veren tamamen çevrimdışı (Offline) çalışan bir yapay zekâ uygulamasıdır.

Uygulama internet bağlantısına ihtiyaç duymaz.

Tüm işlemler kullanıcının bilgisayarında gerçekleştirilir.

Hiçbir veri üçüncü taraf sunuculara gönderilmez.

---

#  Özellikler

- %100 Offline çalışma
- Yerel Yapay Zekâ (Ollama)
- RAG (Retrieval-Augmented Generation)
- PDF yükleme
- Semantic Chunking
- Embedding oluşturma
- Yerel Vector Store
- Çoklu Sohbet Yönetimi
- Kaynak Gösterme
- PDF Dışa Aktarma
- Modern Electron Masaüstü Arayüzü

---

#  Sistem Mimarisi

``text
Electron Desktop

        │

React Frontend

        │

REST API

        │

Spring Boot Backend

        │

──────────────────────────────

PDF Processing

Semantic Chunking

Embedding

Vector Store

Ollama

Qwen3.5

Qwen2.5-VL
``

---

#  Kullanılan Yapay Zekâ Modelleri

## Qwen 3.5

Ana sohbet modelidir.

Görevleri

- Doğal dil işleme
- Kullanıcı sorularını cevaplama
- RAG çıktısını yorumlama

---

## Qwen2.5-VL

Vision Language Model

Görevleri

- Tablo analizi
- Grafik analizi
- Görsel açıklama
- Şema analizi

---

## nomic-embed-text

Embedding modelidir.

Görevi

- Doküman embedding oluşturma
- Soru embedding oluşturma
- Semantic Search

---

#  Kullanılan Teknolojiler

## Frontend

- Electron
- React
- JavaScript
- HTML5
- CSS3

## Backend

- Java 21
- Spring Boot
- Spring Data JPA
- Maven

## AI

- Ollama
- LangChain4j
- Qwen3.5
- Qwen2.5-VL
- nomic-embed-text

## Database

- SQLite

---

#  RAG İş Akışı

``text
PDF

↓

PDFBox

↓

Semantic Chunking

↓

Embedding

↓

Vector Store

↓

User Question

↓

Question Embedding

↓

Similarity Search

↓

Relevant Chunks

↓

Qwen3.5

↓

Answer

↓

Source References
``

---


#  Kurulum

## 1. Ollama kurulumu

https://ollama.com/download

---

## 2. Modelleri indiriniz

bash
ollama pull qwen3.5:9b


bash
ollama pull qwen2.5-vl:7b

bash
ollama pull nomic-embed-text

---

## 3. İBAA Setup dosyasını çalıştırınız.


#  Güvenlik

- %100 Offline
- Veri dışarı çıkmaz.
- Yerel AI kullanılır.
- Kurumsal kullanım için uygundur.



# 👨‍💻 Geliştirici

Kurumsal Yapay Zekâ Projesi

İlkadım Belediyesi Akıllı Asistanı (İBAA)
