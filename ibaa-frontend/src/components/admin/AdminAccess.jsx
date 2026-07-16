import { useEffect, useRef, useState } from "react";
import {
  ShieldCheck,
  X,
  FolderCog,
  Upload,
  Trash2,
  RefreshCcw,
  FileText,
  LoaderCircle,
  CheckCircle2,
  AlertCircle,
} from "lucide-react";
import "./AdminAccess.css";

const TEMP_ADMIN_PASSWORD = "admin123";

const DOCUMENT_API_URL = "http://localhost:8080/api/documents";

export default function AdminAccess() {
  const fileInputRef = useRef(null);

  const [showLogin, setShowLogin] = useState(false);
  const [showManager, setShowManager] = useState(false);

  const [password, setPassword] = useState("");
  const [error, setError] = useState("");

  const [documents, setDocuments] = useState([]);
  const [selectedDocumentId, setSelectedDocumentId] = useState(null);

  const [isLoadingDocuments, setIsLoadingDocuments] = useState(false);
  const [isUploading, setIsUploading] = useState(false);

  const [panelMessage, setPanelMessage] = useState("");
  const [panelError, setPanelError] = useState("");
  const [isDeleting, setIsDeleting] = useState(false);

  const handleLogin = () => {
    if (password !== TEMP_ADMIN_PASSWORD) {
      setError("Şifre hatalı.");
      return;
    }

    setPassword("");
    setError("");
    setShowLogin(false);
    setShowManager(true);
  };

  const loadDocuments = async () => {
    setIsLoadingDocuments(true);
    setPanelError("");

    try {
      const response = await fetch(DOCUMENT_API_URL);

      if (!response.ok) {
        throw new Error("Dosyalar alınamadı.");
      }

      const data = await response.json();

      setDocuments(Array.isArray(data) ? data : []);
    } catch (requestError) {
      console.error("Dosya listesi alınamadı:", requestError);

      setPanelError(
        "Dosyalar görüntülenemedi. Spring Boot backend'in çalıştığından emin olun."
      );
    } finally {
      setIsLoadingDocuments(false);
    }
  };

  useEffect(() => {
    if (showManager) {
      loadDocuments();
    }
  }, [showManager]);

  const openFileSelector = () => {
    setPanelMessage("");
    setPanelError("");
    fileInputRef.current?.click();
  };

  const handleFileSelected = async (event) => {
    const selectedFile = event.target.files?.[0];

    event.target.value = "";

    if (!selectedFile) {
      return;
    }

    const lowerCaseFileName = selectedFile.name.toLowerCase();

    if (
      !lowerCaseFileName.endsWith(".pdf") &&
      !lowerCaseFileName.endsWith(".txt")
    ) {
      setPanelError("Sadece PDF ve TXT dosyaları yüklenebilir.");
      return;
    }

    const formData = new FormData();

    formData.append("file", selectedFile);
    formData.append("sourceModule", "GENERAL");
    formData.append("documentType", "DOCUMENT");

    setIsUploading(true);
    setPanelMessage("");
    setPanelError("");

    try {
      const response = await fetch(`${DOCUMENT_API_URL}/upload`, {
        method: "POST",
        body: formData,
      });

      if (!response.ok) {
        const responseText = await response.text();

        throw new Error(
          responseText || "Dosya yükleme işlemi başarısız oldu."
        );
      }

      const uploadedDocument = await response.json();

      setPanelMessage(
        `${uploadedDocument.fileName || selectedFile.name} başarıyla yüklendi.`
      );

      await loadDocuments();
    } catch (requestError) {
      console.error("Dosya yüklenemedi:", requestError);

      setPanelError(
        requestError.message || "Dosya yüklenirken bir hata oluştu."
      );
    } finally {
      setIsUploading(false);
    }
  };

  const handleUpdateDocument = () => {
    if (!selectedDocumentId) {
      setPanelError("Güncellenecek dosyayı listeden seçin.");
      return;
    }

    setPanelMessage("");
    setPanelError(
      "Dosya güncelleme endpoint'i sonraki backend adımında bağlanacak."
    );
  };

  const handleDeleteDocument = async () => {
  if (!selectedDocumentId) {
    setPanelMessage("");
    setPanelError("Silinecek dosyayı listeden seçin.");
    return;
  }

  const selectedDocument = documents.find(
    (document) => document.id === selectedDocumentId
  );

  if (!selectedDocument) {
    setPanelMessage("");
    setPanelError("Seçili dosya bulunamadı.");
    return;
  }

  const confirmed = window.confirm(
    `"${selectedDocument.fileName}" dosyasını silmek istediğinize emin misiniz?`
  );

  if (!confirmed) {
    return;
  }

  setIsDeleting(true);
  setPanelMessage("");
  setPanelError("");

  try {
    const response = await fetch(
      `${DOCUMENT_API_URL}/${selectedDocumentId}`,
      {
        method: "DELETE",
      }
    );

    if (!response.ok) {
      const responseText = await response.text();

      throw new Error(
        responseText || "Dosya silme işlemi başarısız oldu."
      );
    }

    setPanelMessage(
      `${selectedDocument.fileName} başarıyla silindi.`
    );

    setSelectedDocumentId(null);

    await loadDocuments();
  } catch (requestError) {
    console.error("Dosya silinemedi:", requestError);

    setPanelError(
      requestError.message || "Dosya silinirken bir hata oluştu."
    );
  } finally {
    setIsDeleting(false);
  }
};

 

  const closeLoginModal = () => {
    setShowLogin(false);
    setPassword("");
    setError("");
  };

  const closeManagerModal = () => {
    setShowManager(false);
    setSelectedDocumentId(null);
    setPanelMessage("");
    setPanelError("");
  };

  const formatFileSize = (size) => {
    if (!size) {
      return "0 KB";
    }

    if (size < 1024) {
      return `${size} B`;
    }

    if (size < 1024 * 1024) {
      return `${(size / 1024).toFixed(1)} KB`;
    }

    return `${(size / (1024 * 1024)).toFixed(1)} MB`;
  };

  const formatDate = (dateValue) => {
    if (!dateValue) {
      return "Tarih bilgisi yok";
    }

    return new Date(dateValue).toLocaleString("tr-TR");
  };

  return (
    <>
      <button
        className="adminFloatingButton"
        onClick={() => setShowLogin(true)}
      >
        <ShieldCheck size={18} />
        Yönetici Girişi
      </button>

      {showLogin && (
        <div className="adminOverlay">
          <div className="adminLoginModal">
            <button
              className="adminCloseButton"
              onClick={closeLoginModal}
              aria-label="Yönetici girişini kapat"
            >
              <X size={18} />
            </button>

            <div className="adminModalHeader">
              <ShieldCheck size={26} />
              <h2>Yönetici Girişi</h2>
              <p>
                Dosya yönetim paneline erişmek için yönetici şifresini girin.
              </p>
            </div>

            <input
              className="adminPasswordInput"
              type="password"
              placeholder="Yönetici şifresi"
              value={password}
              autoFocus
              onChange={(event) => {
                setPassword(event.target.value);
                setError("");
              }}
              onKeyDown={(event) => {
                if (event.key === "Enter") {
                  handleLogin();
                }
              }}
            />

            {error && <p className="adminError">{error}</p>}

            <button
              className="adminLoginButton"
              onClick={handleLogin}
            >
              Giriş Yap
            </button>
          </div>
        </div>
      )}

      {showManager && (
        <div className="adminOverlay">
          <div className="adminManagerModal">
            <button
              className="adminCloseButton"
              onClick={closeManagerModal}
              aria-label="Dosya yönetimini kapat"
            >
              <X size={18} />
            </button>

            <div className="adminModalHeader">
              <FolderCog size={28} />

              <h2>Dosya Yönetim Paneli</h2>

              <p>
                Belgeleri görüntüleyebilir, sisteme yeni belge ekleyebilir,
                güncelleyebilir veya silebilirsiniz.
              </p>
            </div>

            <input
              ref={fileInputRef}
              className="adminHiddenFileInput"
              type="file"
              accept=".pdf,.txt,application/pdf,text/plain"
              onChange={handleFileSelected}
            />

            <div className="adminManagerContent">
              <div className="adminActionCard">
                {isUploading ? (
                  <LoaderCircle
                    className="adminSpinner"
                    size={24}
                  />
                ) : (
                  <Upload size={24} />
                )}

                <h3>Dosya Ekle</h3>

                <p>
                  PDF veya TXT belge yükleyerek sisteme dahil edin.
                </p>

                <button
                  onClick={openFileSelector}
                  disabled={isUploading}
                >
                  {isUploading ? "Yükleniyor..." : "Dosya Seç"}
                </button>
              </div>

              <div className="adminActionCard">
                <RefreshCcw size={24} />

                <h3>Dosya Güncelle</h3>

                <p>
                  Seçili belgeyi yeni dosyayla değiştirip yeniden indexleyin.
                </p>

                <button onClick={handleUpdateDocument}>
                  Güncelle
                </button>
              </div>

              <div className="adminActionCard danger">
                {isDeleting ? (
                  <LoaderCircle
                    className="adminSpinner"
                    size={24}
                  />
                ) : (
                  <Trash2 size={24} />
                )}

                <h3>Dosya Sil</h3>

                <p>
                  Seçili belgeyi ve ona ait verileri sistemden kaldırın.
                </p>

                  <button
                  onClick={handleDeleteDocument}
                  disabled={isDeleting || !selectedDocumentId}
                >
                  {isDeleting ? "Siliniyor..." : "Sil"}
                </button>
              </div>
            </div>

            {panelMessage && (
              <div className="adminPanelMessage success">
                <CheckCircle2 size={18} />
                <span>{panelMessage}</span>
              </div>
            )}

            {panelError && (
              <div className="adminPanelMessage error">
                <AlertCircle size={18} />
                <span>{panelError}</span>
              </div>
            )}

            <div className="adminFileList">
              <div className="adminFileListHeader">
                <div>
                  <h3>Yüklü Dosyalar</h3>
                  <span>{documents.length} belge</span>
                </div>

                <button
                  className="adminRefreshButton"
                  onClick={loadDocuments}
                  disabled={isLoadingDocuments}
                >
                  <RefreshCcw
                    className={
                      isLoadingDocuments ? "adminSpinner" : ""
                    }
                    size={17}
                  />

                  Yenile
                </button>
              </div>

              {isLoadingDocuments ? (
                <div className="adminFileListState">
                  <LoaderCircle
                    className="adminSpinner"
                    size={22}
                  />

                  <span>Dosyalar yükleniyor...</span>
                </div>
              ) : documents.length === 0 ? (
                <div className="adminFileListState">
                  <FileText size={22} />

                  <span>Henüz hiç dosya yüklenmedi.</span>
                </div>
              ) : (
                <div className="adminFileItems">
                  {documents.map((document) => {
                    const isSelected =
                      selectedDocumentId === document.id;

                    return (
                      <button
                        key={document.id}
                        type="button"
                        className={
                          isSelected
                            ? "adminFileItem selected"
                            : "adminFileItem"
                        }
                        onClick={() =>
                          setSelectedDocumentId(document.id)
                        }
                      >
                        <FileText size={19} />

                        <div className="adminFileInfo">
                          <strong>{document.fileName}</strong>

                          <span>
                            {formatFileSize(document.fileSize)}
                            {" • "}
                            {document.status}
                            {" • "}
                            {document.chunkCount || 0} parça
                          </span>

                          <span>
                            {formatDate(document.uploadedAt)}
                          </span>
                        </div>
                      </button>
                    );
                  })}
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </>
  );
}