"use client";

import type { TemplateCategory } from "@/lib/types";

interface CategoryTabsProps {
  categories: TemplateCategory[];
  activeCategory: string;
  onChange: (categoryCode: string) => void;
}

export function CategoryTabs({ categories, activeCategory, onChange }: CategoryTabsProps) {
  const tabs = [{ code: "all", name: "全部" }, ...categories.map(({ code, name }) => ({ code, name }))];

  return (
    <div role="tablist" aria-label="模板分类" className="flex flex-wrap gap-2">
      {tabs.map((tab) => {
        const active = tab.code === activeCategory;
        return (
          <button
            key={tab.code}
            type="button"
            role="tab"
            aria-selected={active}
            onClick={() => onChange(tab.code)}
            className={`h-8 rounded-full px-4 text-xs font-medium transition-colors ${
              active
                ? "bg-ink text-canvas"
                : "border border-line bg-surface text-muted hover:bg-surface-hover hover:text-ink"
            }`}
          >
            {tab.name}
          </button>
        );
      })}
    </div>
  );
}
