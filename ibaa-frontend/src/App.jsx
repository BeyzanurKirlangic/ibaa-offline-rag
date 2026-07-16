import { useEffect, useState } from "react";

import AdminAccess from "./components/admin/AdminAccess";
import Sidebar from "./components/Sidebar";
import ChatArea from "./components/ChatArea";
import SourcePanel from "./components/SourcePanel";

const CONVERSATIONS_STORAGE_KEY = "ibaa-conversations";
const ACTIVE_CONVERSATION_STORAGE_KEY =
  "ibaa-active-conversation-id";
const DARK_MODE_STORAGE_KEY = "ibaa-dark-mode";

const createConversation = () => ({
  id: crypto.randomUUID(),
  title: "Yeni Sohbet",
  preview: "Henüz mesaj yok.",
  time: "",
  group: "Bugün",
  messages: [],
  sources: [],
});

const loadConversations = () => {
  try {
    const savedConversations = localStorage.getItem(
      CONVERSATIONS_STORAGE_KEY
    );

    if (!savedConversations) {
      return [createConversation()];
    }

    const parsedConversations = JSON.parse(
      savedConversations
    );

    if (
      !Array.isArray(parsedConversations) ||
      parsedConversations.length === 0
    ) {
      return [createConversation()];
    }

    return parsedConversations.map((conversation) => ({
      id: conversation.id || crypto.randomUUID(),
      title: conversation.title || "Yeni Sohbet",
      preview:
        conversation.preview || "Henüz mesaj yok.",
      time: conversation.time || "",
      group: conversation.group || "Bugün",
      messages: Array.isArray(conversation.messages)
        ? conversation.messages
        : [],
      sources: Array.isArray(conversation.sources)
        ? conversation.sources
        : [],
    }));
  } catch (error) {
    console.error(
      "Sohbet geçmişi yüklenemedi:",
      error
    );

    return [createConversation()];
  }
};

const loadDarkMode = () => {
  try {
    return (
      localStorage.getItem(DARK_MODE_STORAGE_KEY) ===
      "true"
    );
  } catch {
    return false;
  }
};

export default function App() {
  const [isDarkMode, setIsDarkMode] = useState(
    loadDarkMode
  );

  const [conversations, setConversations] = useState(
    loadConversations
  );

  const [activeConversationId, setActiveConversationId] =
    useState(() => {
      const savedActiveConversationId =
        localStorage.getItem(
          ACTIVE_CONVERSATION_STORAGE_KEY
        );

      const conversationExists = conversations.some(
        (conversation) =>
          conversation.id === savedActiveConversationId
      );

      return conversationExists
        ? savedActiveConversationId
        : conversations[0].id;
    });

  /*
   * Sohbet listesi her değiştiğinde otomatik kaydedilir.
   */
  useEffect(() => {
    try {
      localStorage.setItem(
        CONVERSATIONS_STORAGE_KEY,
        JSON.stringify(conversations)
      );
    } catch (error) {
      console.error(
        "Sohbet geçmişi kaydedilemedi:",
        error
      );
    }
  }, [conversations]);

  /*
   * Seçili sohbet ayrıca kaydedilir.
   */
  useEffect(() => {
    if (!activeConversationId) {
      return;
    }

    localStorage.setItem(
      ACTIVE_CONVERSATION_STORAGE_KEY,
      activeConversationId
    );
  }, [activeConversationId]);

  /*
   * Koyu mod tercihi de korunur.
   */
  useEffect(() => {
    localStorage.setItem(
      DARK_MODE_STORAGE_KEY,
      String(isDarkMode)
    );
  }, [isDarkMode]);

  const activeConversation =
    conversations.find(
      (conversation) =>
        conversation.id === activeConversationId
    ) || conversations[0];

  const createNewConversation = () => {
    const newConversation = createConversation();

    setConversations((previousConversations) => [
      newConversation,
      ...previousConversations,
    ]);

    setActiveConversationId(newConversation.id);
  };

  const updateActiveConversation = (updates) => {
    setConversations((previousConversations) =>
      previousConversations.map((conversation) =>
        conversation.id === activeConversationId
          ? {
              ...conversation,
              ...updates,
            }
          : conversation
      )
    );
  };

  const deleteActiveConversation = () => {
    setConversations((previousConversations) => {
      const remainingConversations =
        previousConversations.filter(
          (conversation) =>
            conversation.id !== activeConversationId
        );

      if (remainingConversations.length === 0) {
        const newConversation = createConversation();

        setActiveConversationId(newConversation.id);

        return [newConversation];
      }

      setActiveConversationId(
        remainingConversations[0].id
      );

      return remainingConversations;
    });
  };

  return (
    <div className={isDarkMode ? "page dark" : "page"}>
      <section className="appWindow">
        <div className="contentShell">
          <Sidebar
            isDarkMode={isDarkMode}
            setIsDarkMode={setIsDarkMode}
            conversations={conversations}
            activeConversationId={
              activeConversationId
            }
            onSelectConversation={
              setActiveConversationId
            }
            onNewConversation={
              createNewConversation
            }
          />

          <ChatArea
            conversation={activeConversation}
            updateConversation={
              updateActiveConversation
            }
            deleteConversation={
              deleteActiveConversation
            }
          />

          <SourcePanel
            sources={
              activeConversation?.sources || []
            }
          />

          <AdminAccess />
        </div>
      </section>
    </div>
  );
}