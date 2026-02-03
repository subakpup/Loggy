import React, { useState } from 'react';
import { X, GitBranch } from 'lucide-react';
import { Input, Button } from '../common';

interface CreateBranchModalProps {
    isOpen: boolean;
    onClose: () => void;
    onCreate: (name: string, description: string) => void;
}

export const CreateBranchModal = ({ isOpen, onClose, onCreate }: CreateBranchModalProps) => {
    const [name, setName] = useState("");
    const [description, setDescription] = useState("");
    const [error, setError] = useState("");

    if (!isOpen) return null;

    const handleSubmit = (e: React.FormEvent) => {
        e.preventDefault();

        if (!name.trim()) {
            setError("Branch name is required");
            return;
        }

        if (name.length > 80) {
            setError("Branch name must be less than 80 characters");
            return;
        }

        onCreate(name, description);
        setName("");
        setDescription("");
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
                        <div className="p-1.5 rounded-lg bg-[#a371f7]/20 text-[#a371f7]">
                            <GitBranch size={18} />
                        </div>
                        Create New Branch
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
                    <div className="space-y-4">
                        {/* Name Input */}
                        <div className="space-y-2">
                            <label className="text-sm font-bold text-[#c9d1d9] flex justify-between">
                                Branch Name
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
                                placeholder="e.g. feature/login-page"
                                className={error ? "border-[#f78166] focus:border-[#f78166]" : "font-mono text-sm"}
                                autoFocus
                            />
                            {error && <p className="text-xs text-[#f78166] mt-1 flex items-center gap-1"><X size={12} /> {error}</p>}
                        </div>

                        {/* Description Input */}
                        <div className="space-y-2">
                            <label className="text-sm font-bold text-[#c9d1d9]">
                                Description <span className="text-[#8b949e] font-normal">(Optional)</span>
                            </label>
                            <textarea
                                value={description}
                                onChange={(e) => setDescription(e.target.value)}
                                placeholder="What is this branch for?"
                                className="w-full bg-[#0d1117] border border-[#30363d] rounded-lg p-3 text-sm text-[#c9d1d9] placeholder-[#8b949e] focus:outline-none focus:border-[#58a6ff] transition-colors resize-none h-24"
                            />
                        </div>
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
                            Create Branch
                        </Button>
                    </div>
                </form>

            </div>
        </div>
    );
};


