import React, { useState } from 'react';
import { X, Users } from 'lucide-react';
import { Input, Button } from '../common';

interface CreateTeamModalProps {
    isOpen: boolean;
    onClose: () => void;
    onCreate: (name: string) => void;
}

const CreateTeamModal = ({ isOpen, onClose, onCreate }: CreateTeamModalProps) => {
    const [name, setName] = useState("");
    const [error, setError] = useState("");

    if (!isOpen) return null;

    const handleSubmit = (e: React.FormEvent) => {
        e.preventDefault();

        if (!name.trim()) {
            setError("Team name is required");
            return;
        }

        if (name.length > 80) {
            setError("Team name must be less than 80 characters");
            return;
        }

        onCreate(name);
        setName("");
        setError("");
        onClose();
    };

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
            {/* Backdrop */}
            <div
                className="absolute inset-0 bg-black/60 backdrop-blur-sm transition-opacity"
                onClick={onClose}
            />

            {/* Modal Content */}
            <div className="relative w-full max-w-md bg-[#161b22] border border-[#30363d] rounded-2xl shadow-[0_0_50px_rgba(0,0,0,0.5)] overflow-hidden animate-fade-in-up">

                {/* Header */}
                <div className="px-6 py-4 border-b border-[#30363d] flex items-center justify-between bg-[#0d1117]/50">
                    <h3 className="text-lg font-bold text-white flex items-center gap-2">
                        <div className="p-1.5 rounded-lg bg-[#238636]/20 text-[#3fb950]">
                            <Users size={18} />
                        </div>
                        Create New Team
                    </h3>
                    <button
                        onClick={onClose}
                        className="p-1 text-[#8b949e] hover:text-[#f78166] hover:bg-[#30363d]/50 rounded-md transition-colors"
                    >
                        <X size={18} />
                    </button>
                </div>

                {/* Body */}
                <form onSubmit={handleSubmit} className="p-6 space-y-6">
                    <div className="space-y-2">
                        <label className="text-sm font-bold text-[#c9d1d9] flex justify-between">
                            Team Name
                            <span className={`text-xs ${name.length > 80 ? 'text-[#f78166]' : 'text-[#8b949e]'}`}>
                                {name.length}/80
                            </span>
                        </label>
                        <Input
                            value={name}
                            onChange={(e) => {
                                setName(e.target.value);
                                if (error) setError("");
                            }}
                            placeholder="e.g. Loggy Developers"
                            className={error ? "border-[#f78166] focus:border-[#f78166]" : ""}
                            autoFocus
                        />
                        {error && <p className="text-xs text-[#f78166] mt-1 flex items-center gap-1"><X size={12} /> {error}</p>}
                        <p className="text-xs text-[#8b949e]">
                            Great team names are short and memorable.
                        </p>
                    </div>

                    <div className="flex justify-end gap-3 pt-4 border-t border-[#30363d]/50">
                        <Button
                            variant="secondary"
                            onClick={onClose}
                            type="button"
                        >
                            Cancel
                        </Button>
                        <Button
                            variant="primary"
                            type="submit"
                            disabled={!name.trim() || name.length > 80}
                            className="bg-[#238636] hover:bg-[#2ea043] border-[#238636] text-white"
                        >
                            Create Team
                        </Button>
                    </div>
                </form>

            </div>
        </div>
    );
};

export default CreateTeamModal;
