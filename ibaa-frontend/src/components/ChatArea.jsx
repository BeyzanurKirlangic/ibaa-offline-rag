import {
  MoreVertical, Star, Copy, Volume2, Send,
  Mic,  Trash2, Pencil, Download
} from "lucide-react";
import { useEffect, useRef, useState } from "react";
import html2pdf from "html2pdf.js";


export default function ChatArea({
  conversation,
  updateConversation,
  deleteConversation,
}) {
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const [copied, setCopied] = useState(false);
  const [isRenameOpen, setIsRenameOpen] = useState(false);
  const [isDeleteOpen, setIsDeleteOpen] = useState(false);
  const [newTitle, setNewTitle] = useState(conversation?.title || "Yeni Sohbet");
  const [inputValue, setInputValue] = useState("");
  const [isLoading, setIsLoading] = useState(false);
  const exportRef = useRef(null);
  const [isExporting, setIsExporting] = useState(false);

  const messages = conversation?.messages || [];

  useEffect(() => {
    setNewTitle(conversation?.title || "Yeni Sohbet");
    setInputValue("");
  }, [conversation?.id]);

  const sendMessage = async () => {
    const question = inputValue.trim();

    if (!question || isLoading) return;

    setInputValue("");

    const userMessage = {
      role: "user",
      text: question,
      time: new Date().toLocaleTimeString("tr-TR", {
        hour: "2-digit",
        minute: "2-digit",
      }),
    };

    const nextTitle =
      conversation.title === "Yeni Sohbet"
        ? question.slice(0, 36)
        : conversation.title;

    updateConversation({
      title: nextTitle,
      preview: question.slice(0, 42),
      time: userMessage.time,
      messages: [...messages, userMessage],
    });

    setIsLoading(true);

    try {
      const response = await fetch("http://localhost:8080/api/chat/ask", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ question }),
      });

      if (!response.ok) {
        throw new Error("Backend cevap vermedi.");
      }

      const data = await response.json();

      const botMessage = {
        role: "bot",
        text: data.answer || "Cevap oluşturulamadı.",
        time: new Date().toLocaleTimeString("tr-TR", {
          hour: "2-digit",
          minute: "2-digit",
        }),
      };

      const mappedSources = (data.sources || []).map((source, index) => ({
        title: source.fileName || `Kaynak ${index + 1}`,
        page: source.pageNumber ? `Sayfa ${source.pageNumber}` : "Sayfa bilgisi yok",
        openUrl: source.openUrl,
        preview: source.preview,
      }));

      updateConversation({
        title: nextTitle,
        preview: botMessage.text.slice(0, 42),
        time: botMessage.time,
        messages: [...messages, userMessage, botMessage],
        sources: mappedSources,
      });
    } catch {
      const errorMessage = {
        role: "bot",
        text: "Backend bağlantısı kurulamadı. Spring Boot çalışıyor mu kontrol et.",
        time: new Date().toLocaleTimeString("tr-TR", {
          hour: "2-digit",
          minute: "2-digit",
        }),
      };

      updateConversation({
        messages: [...messages, userMessage, errorMessage],
        sources: [],
      });
    } finally {
      setIsLoading(false);
    }
  };

  const createSafeFileName = (value) => {
  const safeTitle = (value || "Yeni Sohbet")
    .replace(/[<>:"/\\|?*\u0000-\u001F]/g, "")
    .replace(/\s+/g, "_")
    .slice(0, 60);

  const now = new Date();

  const date = now.toLocaleDateString("sv-SE");

  const time = now
    .toLocaleTimeString("tr-TR", {
      hour: "2-digit",
      minute: "2-digit",
    })
    .replace(":", "-");

  return `IBAA_${safeTitle}_${date}_${time}.pdf`;
};

const exportChatAsPDF = async () => {
  if (!exportRef.current || messages.length === 0 || isExporting) {
    return;
  }

  setIsExporting(true);

  try {
    const options = {
      margin: [12, 12, 14, 12],
      filename: createSafeFileName(conversation?.title),

      image: {
        type: "jpeg",
        quality: 0.96,
      },

      html2canvas: {
        scale: 2,
        useCORS: true,
        backgroundColor: "#ffffff",
        logging: false,
      },

      jsPDF: {
        unit: "mm",
        format: "a4",
        orientation: "portrait",
      },

      pagebreak: {
        mode: ["css", "legacy"],
        avoid: [
          ".pdfMessageBlock",
          ".pdfSourceBlock",
          ".pdfHeader",
        ],
      },
    };

    await html2pdf()
      .set(options)
      .from(exportRef.current)
      .save();
  } catch (error) {
    console.error("PDF dışa aktarma hatası:", error);
  } finally {
    setIsExporting(false);
  }
};

  return (
    <main className="chatArea">
      <div className="pdfExportContainer">
  <div ref={exportRef} className="pdfDocument">
    <header className="pdfHeader">
      <div className="pdfBrand">
        <img
          src="/logo.jpg"
          alt="İlkadım Belediyesi"
        />

        <div>
          <h1>İLKADIM BELEDİYESİ</h1>
          <p>İBAA Offline RAG Sohbet Kaydı</p>
        </div>
      </div>

      <div className="pdfMeta">
        <strong>
          {conversation?.title || "Yeni Sohbet"}
        </strong>

        <span>
          Oluşturulma tarihi:{" "}
          {new Date().toLocaleString("tr-TR")}
        </span>
      </div>
    </header>

    <section className="pdfConversation">
      {messages.map((message, index) => (
        <article
          key={`pdf-${index}`}
          className={`pdfMessageBlock ${
            message.role === "user"
              ? "pdfUserMessage"
              : "pdfAssistantMessage"
          }`}
        >
          <h2>
            {message.role === "user"
              ? "Kullanıcı"
              : "İBAA Asistan"}
          </h2>

          <p>{message.text}</p>

          {message.time && (
            <small>{message.time}</small>
          )}
        </article>
      ))}
    </section>

    {conversation?.sources?.length > 0 && (
      <section className="pdfSources">
        <h2>Kaynaklar</h2>

        {conversation.sources.map((source, index) => (
          <div
            key={`source-${index}`}
            className="pdfSourceBlock"
          >
            <strong>
              {source.title || `Kaynak ${index + 1}`}
            </strong>

            <span>{source.page || ""}</span>

            {source.preview && (
              <p>{source.preview}</p>
            )}
          </div>
        ))}
      </section>
    )}

    <footer className="pdfFooter">
      Bu belge İBAA Offline RAG tarafından yerel olarak
      oluşturulmuştur.
    </footer>
  </div>
</div>
      <header className="topBar">
        <div className="titleWrap">
          <h2>{conversation?.title || "Yeni Sohbet"}</h2>
          <Star size={20} />
        </div>

        <div className="moreMenuWrap">
          <button
            className="circleButton"
            onClick={() => setIsMenuOpen(!isMenuOpen)}
          >
            <MoreVertical size={20} />
          </button>

          {isMenuOpen && (
            <div className="dropdown">
              <button
                onClick={() => {
                  setNewTitle(conversation.title);
                  setIsRenameOpen(true);
                  setIsMenuOpen(false);
                }}
              >
                <Pencil size={17} /> Sohbeti Yeniden Adlandır
              </button>

              <button
                onClick={() => {
                  setIsDeleteOpen(true);
                  setIsMenuOpen(false);
                }}
              >
                <Trash2 size={17} /> Sohbeti Sil
              </button>

              <button
                disabled={isExporting || messages.length === 0}
                onClick={async () => {
                  setIsMenuOpen(false);
                  await exportChatAsPDF();
                }}
              >
                <Download size={17} />
                {isExporting
                  ? "PDF Hazırlanıyor..."
                  : "PDF Olarak Dışa Aktar"}
              </button>
            </div>
          )}
        </div>
      </header>

      <div className="messages">
        {messages.length === 0 ? (
          <div className="emptyChat">
            <h2>Size nasıl yardımcı olabilirim?</h2>
            <p>Mesajınızı yazarak belge havuzundaki içerikler hakkında soru sorabilirsiniz.</p>
          </div>
        ) : (
          <>
            {messages.map((message, index) =>
              message.role === "user" ? (
                <div className="userMsg" key={index}>
                  {message.text}
                  <span>{message.time} ✓✓</span>
                </div>
              ) : (
                <div className="botRow" key={index}>
                  <div className="botLogo">
                    <div className="miniSun" />
                  </div>

                  <div>
                    <div className="botMsg">
                      <p>{message.text}</p>
                      <span className="msgTime">{message.time}</span>
                    </div>

                    <div className="actions">
                      <div className="copyWrapper">
                        <button
                          onClick={() => {
                            navigator.clipboard.writeText(message.text);
                            setCopied(true);
                            setTimeout(() => setCopied(false), 2000);
                          }}
                        >
                          <Copy size={18} />
                        </button>

                        {copied && (
                          <div className="copyTooltip">Kopyalandı ✓</div>
                        )}
                      </div>

                      <button>
                        <Volume2 size={18} />
                      </button>
                    </div>
                  </div>
                </div>
              )
            )}

            {isLoading && (
              <div className="botRow">
                <div className="botLogo">
                  <div className="miniSun" />
                </div>

                <div className="botMsg">
                  <p>Yanıt hazırlanıyor...</p>
                </div>
              </div>
            )}
          </>
        )}
      </div>

     <div className="composer">
  <textarea
  className="messageInput"
  placeholder="Mesajınızı yazın..."
  value={inputValue}
  rows={1}
  disabled={isLoading}
  onChange={(e) => {
    setInputValue(e.target.value);

    e.target.style.height = "auto";
    e.target.style.height = `${Math.min(e.target.scrollHeight, 140)}px`;
  }}
  onKeyDown={(e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      sendMessage();

      e.currentTarget.style.height = "auto";
    }
  }}
/>

  <div className="composerBottom">
    <div />

    <div className="rightTools">
      <button
        type="button"
        onClick={sendMessage}
        disabled={isLoading || !inputValue.trim()}
        aria-label="Mesaj gönder"
      >
        <Send size={22} />
      </button>
    </div>
  </div>
</div>

      <p className="notice">
        İBAA Asistan, hata yapabilir. Önemli bilgileri kaynaklardan doğrulayınız.
      </p>

      {isRenameOpen && (
        <div className="modalOverlay">
          <div className="renameModal">
            <h3>Sohbeti Yeniden Adlandır</h3>

            <input
              value={newTitle}
              onChange={(e) => setNewTitle(e.target.value)}
              placeholder="Yeni sohbet adı"
            />

            <div className="modalActions">
              <button onClick={() => setIsRenameOpen(false)}>İptal</button>

              <button
                onClick={() => {
                  updateConversation({ title: newTitle });
                  setIsRenameOpen(false);
                }}
              >
                Kaydet
              </button>
            </div>
          </div>
        </div>
      )}

      {isDeleteOpen && (
        <div className="modalOverlay">
          <div className="deleteModal">
            <h3>Sohbeti Sil</h3>

            <p>Bu sohbeti silmek istediğinize emin misiniz?</p>

            <div className="modalActions">
              <button onClick={() => setIsDeleteOpen(false)}>İptal</button>

              <button
                className="deleteButton"
                onClick={() => {
                  deleteConversation();
                  setIsDeleteOpen(false);
                }}
              >
                Sil
              </button>
            </div>
          </div>
        </div>
      )}
    </main>
  );
}