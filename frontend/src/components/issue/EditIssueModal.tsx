import { useState, useEffect } from 'react';
import { X, Save } from 'lucide-react';
import Input from '../common/Input';
import Button from '../common/Button';

interface EditIssueModalProps {
    isOpen: boolean;
    onClose: () => void;
    onUpdate: (name: string, detail: string) => Promise<void>;
    initialName: string;
    initialDetail: string;
}

export const EditIssueModal = ({ isOpen, onClose, onUpdate, initialName, initialDetail }: EditIssueModalProps) => {
    const [name, setName] = useState(initialName);
    const [detail, setDetail] = useState(initialDetail);
    const [isLoading, setIsLoading] = useState(false);

    useEffect(() => {
        if (isOpen) {
            setName(initialName);
            setDetail(initialDetail);
        }
    }, [isOpen, initialName, initialDetail]);

    if (!isOpen) return null;

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!name.trim()) return;

        setIsLoading(true);
        try {
            await onUpdate(name, detail);
            onClose();
        } catch (error) {
            console.error("Failed to update issue", error);
        } finally {
            setIsLoading(false);
        }
    };

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
            {/* Backdrop */}
            <div className="absolute inset-0 bg-black/60 backdrop-blur-sm transition-opacity" onClick={onClose} />

            {/* Modal Content */}
            <div className="relative w-full max-w-md bg-[#161b22] border border-[#30363d] rounded-2xl shadow-[0_0_50px_rgba(0,0,0,0.5)] overflow-hidden animate-fade-in-up">
                {/* Header */}
                <div className="flex items-center justify-between p-4 border-b border-[#30363d] bg-[#0d1117]/50">
                    <h3 className="text-lg font-bold text-white">Edit Issue</h3>
                    <button onClick={onClose} className="text-[#8b949e] hover:text-white transition-colors">
                        <X size={20} />
                    </button>
                </div>

                {/* Form */}
                <form onSubmit={handleSubmit} className="p-6 space-y-4">
                    <div className="space-y-2">
                        <label className="text-sm font-bold text-[#c9d1d9] ml-1">Issue Name</label>
                        <Input
                            placeholder="e.g. Fix login bug"
                            value={name}
                            onChange={(e: React.ChangeEvent<HTMLInputElement>) => setName(e.target.value)}
                            autoFocus
                        />
                    </div>
                    <div className="space-y-2">
                        <label className="text-sm font-bold text-[#c9d1d9] ml-1">Detail</label>
                        <textarea
                            className="w-full h-32 bg-[#0d1117] border border-[#30363d] rounded-lg p-3 text-sm text-[#c9d1d9] placeholder-[#8b949e] focus:outline-none focus:border-[#1f6feb] resize-none transition-colors"
                            placeholder="Describe the issue..."
                            value={detail}
                            onChange={(e) => setDetail(e.target.value)}
                        />
                    </div>

                    <div className="flex justify-end gap-3 pt-2">
                        <Button variant="secondary" onClick={onClose} type="button">
                            Cancel
                        </Button>
                        <Button variant="primary" type="submit" disabled={!name.trim() || isLoading} className="flex items-center gap-2">
                            <Save size={16} />
                            {isLoading ? 'Saving...' : 'Save Changes'}
                        </Button>
                    </div>
                </form>
            </div>
        </div>
    );
};
