import React from 'react';
import { ChevronRight, Settings } from 'lucide-react';

interface BreadcrumbItem {
  label: string;
  onClick?: () => void;
}

interface PageHeaderProps {
  breadcrumbs?: BreadcrumbItem[];
  title?: string;
  titleIcon?: React.ReactNode;
  actions?: React.ReactNode;
  showSettings?: boolean;
  onSettingsClick?: () => void;
  className?: string;
}

const PageHeader: React.FC<PageHeaderProps> = ({
  breadcrumbs = [],
  title,
  titleIcon,
  actions,
  showSettings = false,
  onSettingsClick,
  className = '',
}) => {
  return (
    <header className={`h-16 border-b border-[#30363d]/50 flex items-center justify-between px-6 bg-[#161b22]/30 backdrop-blur-md ${className}`}>
      <div className="flex items-center gap-3">
        {/* Breadcrumbs */}
        {breadcrumbs.length > 0 && (
          <nav className="flex items-center text-sm text-[#8b949e]">
            {breadcrumbs.map((item, index) => (
              <React.Fragment key={index}>
                {index > 0 && <ChevronRight size={14} className="mx-2" />}
                <span
                  className={`${item.onClick ? 'hover:text-[#58a6ff] cursor-pointer' : ''}`}
                  onClick={item.onClick}
                >
                  {item.label}
                </span>
              </React.Fragment>
            ))}
          </nav>
        )}

        {/* Title */}
        {title && (
          <div className="flex items-center gap-2">
            {titleIcon}
            <span className="text-lg font-bold text-white">{title}</span>
          </div>
        )}
      </div>

      {/* Actions */}
      <div className="flex items-center gap-4">
        {actions}
        {showSettings && (
          <button
            onClick={onSettingsClick}
            className="text-[#8b949e] hover:text-white cursor-pointer"
          >
            <Settings size={20} />
          </button>
        )}
      </div>
    </header>
  );
};

export default PageHeader;
