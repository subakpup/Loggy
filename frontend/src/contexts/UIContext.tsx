import { createContext, useContext, useState, type ReactNode } from 'react';

interface UIContextType {
    isBranchChatOpen: boolean;
    setIsBranchChatOpen: (open: boolean) => void;
}

const UIContext = createContext<UIContextType | undefined>(undefined);

export const UIProvider = ({ children }: { children: ReactNode }) => {
    const [isBranchChatOpen, setIsBranchChatOpen] = useState(false);

    return (
        <UIContext.Provider value={{ isBranchChatOpen, setIsBranchChatOpen }}>
            {children}
        </UIContext.Provider>
    );
};

export const useUI = () => {
    const context = useContext(UIContext);
    if (context === undefined) {
        throw new Error('useUI must be used within a UIProvider');
    }
    return context;
};
