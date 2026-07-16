export default function SourcePanel({ sources = [] }) {
  const openSource = (source) => {
    if (!source.openUrl) return;

    const fullUrl = source.openUrl.startsWith("http")
      ? source.openUrl
      : `http://localhost:8080${source.openUrl}`;

    window.open(fullUrl, "_blank");
  };

  return (
    <aside className="rightPanel">
      <div className="sourceCard">
        <h3>Kaynaklar</h3>

        <div className="sourceList">
          {sources.length === 0 ? (
            <p className="emptySource">Henüz kaynak yok.</p>
          ) : (
            sources.map((source, index) => (
              <button
                className="sourceLine"
                key={`${source.title}-${source.page}-${index}`}
                onClick={() => openSource(source)}
                title={source.preview || ""}
              >
                <span className="sourceDot"></span>

                <div>
                  <strong>{source.title}</strong>
                  <small>{source.page}</small>
                </div>
              </button>
            ))
          )}
        </div>
      </div>
    </aside>
  );
}