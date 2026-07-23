
import { Fragment, useMemo, useState } from "react";
import {
  MessageSquare,
  Moon,
  Plus,
  Search,
} from "lucide-react";

export default function Sidebar({
  isDarkMode,
  setIsDarkMode,
  conversations = [],
  activeConversationId,
  onSelectConversation,
  onNewConversation,
}) {
  const [searchText, setSearchText] = useState("");

  const filteredConversations = useMemo(() => {
    const normalizedSearch = searchText
      .trim()
      .toLocaleLowerCase("tr-TR");

    if (!normalizedSearch) {
      return conversations;
    }

    return conversations.filter((conversation) => {
      const title = conversation.title || "";
      const preview = conversation.preview || "";

      return (
        title
          .toLocaleLowerCase("tr-TR")
          .includes(normalizedSearch) ||
        preview
          .toLocaleLowerCase("tr-TR")
          .includes(normalizedSearch)
      );
    });
  }, [conversations, searchText]);

  let lastGroup = "";

  return (
    <aside className="sidebar">
      <div className="sidebarTop">
        <div className="brand">
          <img
            src="./logo.jpg"
            alt="İlkadım Belediyesi"
            className="realLogo"
          />

          <div>
            <h1>İLKADIM</h1>
            <p>BELEDİYESİ</p>
          </div>
        </div>

        <p className="subtitle">
          Akıllı Belediye Asistanı
        </p>

        <button
          type="button"
          className="newChat"
          onClick={onNewConversation}
        >
          <Plus size={20} />
          Yeni Sohbet
        </button>
      </div>

      <div className="sidebarConversationSection">
        <div className="sidebarConversationHeader">
          <h2>Sohbetler</h2>
        </div>

        <div className="sidebarSearchBox">
          <Search size={17} />

          <input
            type="text"
            placeholder="Sohbet ara..."
            value={searchText}
            onChange={(event) =>
              setSearchText(event.target.value)
            }
          />
        </div>

        <div className="sidebarChatItems">
          {filteredConversations.length === 0 ? (
            <p className="sidebarEmptyChatList">
              {searchText.trim()
                ? "Aramanızla eşleşen sohbet bulunamadı."
                : "Henüz sohbet bulunmuyor."}
            </p>
          ) : (
            filteredConversations.map((conversation) => {
              const group = conversation.group || "";
              const showGroup =
                group && group !== lastGroup;

              if (group) {
                lastGroup = group;
              }

              const isSelected =
                conversation.id === activeConversationId;

              return (
                <Fragment key={conversation.id}>
                  {showGroup && (
                    <p className="sidebarGroupLabel">
                      {group}
                    </p>
                  )}

                  <button
                    type="button"
                    className={
                      isSelected
                        ? "sidebarChatItem selected"
                        : "sidebarChatItem"
                    }
                    onClick={() =>
                      onSelectConversation?.(
                        conversation.id
                      )
                    }
                  >
                    <MessageSquare
                      className="sidebarChatIcon"
                      size={18}
                    />

                    <div className="sidebarChatContent">
                      <div className="sidebarChatTitleRow">
                        <strong>
                          {conversation.title ||
                            "Yeni Sohbet"}
                        </strong>

                        <small>
                          {conversation.time || ""}
                        </small>
                      </div>

                      <span>
                        {conversation.preview ||
                          "Henüz mesaj yok."}
                      </span>
                    </div>
                  </button>
                </Fragment>
              );
            })
          )}
        </div>
      </div>

      <div className="sidebarBottom">
        <div className="darkMode">
          <div>
            <Moon size={20} />
            Koyu Mod
          </div>

          <button
            type="button"
            className={
              isDarkMode
                ? "toggle active"
                : "toggle"
            }
            onClick={() =>
              setIsDarkMode((current) => !current)
            }
            aria-label="Koyu modu değiştir"
          >
            <span />
          </button>
        </div>
      </div>
    </aside>
  );
}