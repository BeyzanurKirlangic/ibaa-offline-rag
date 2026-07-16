import { Fragment, useMemo, useState } from "react";
import { Search } from "lucide-react";

export default function ChatList({
  conversations = [],
  activeConversationId,
  onSelectConversation,
}) {
  const [searchText, setSearchText] = useState("");

  const filteredConversations = useMemo(() => {
    const normalizedSearch = searchText.trim().toLocaleLowerCase("tr-TR");

    if (!normalizedSearch) {
      return conversations;
    }

    return conversations.filter((conversation) => {
      const title = conversation.title || "";
      const preview = conversation.preview || "";

      return (
        title.toLocaleLowerCase("tr-TR").includes(normalizedSearch) ||
        preview.toLocaleLowerCase("tr-TR").includes(normalizedSearch)
      );
    });
  }, [conversations, searchText]);

  let lastGroup = "";

  return (
    <section className="chatList">
      <div className="chatListHeader">
        <h2>Sohbetler</h2>
      </div>

      <div className="searchBox">
        <Search size={18} />

        <input
          type="text"
          placeholder="Sohbet ara..."
          value={searchText}
          onChange={(event) => setSearchText(event.target.value)}
        />
      </div>

      <div className="chatItems">
        {filteredConversations.length === 0 ? (
          <p className="emptyChatList">
            {searchText.trim()
              ? "Aramanızla eşleşen sohbet bulunamadı."
              : "Henüz sohbet bulunmuyor."}
          </p>
        ) : (
          filteredConversations.map((conversation) => {
            const group = conversation.group || "";
            const showGroup = group && group !== lastGroup;

            if (group) {
              lastGroup = group;
            }

            const isSelected =
              conversation.id === activeConversationId;

            return (
              <Fragment key={conversation.id}>
                {showGroup && (
                  <p className="groupLabel">{group}</p>
                )}

                <button
                  type="button"
                  className={
                    isSelected
                      ? "chatItem selected"
                      : "chatItem"
                  }
                  onClick={() =>
                    onSelectConversation?.(conversation.id)
                  }
                >
                  <div>
                    <strong>
                      {conversation.title || "Yeni Sohbet"}
                    </strong>

                    <span>
                      {conversation.preview || "Henüz mesaj yok."}
                    </span>
                  </div>

                  <small>{conversation.time || ""}</small>
                </button>
              </Fragment>
            );
          })
        )}
      </div>
    </section>
  );
}