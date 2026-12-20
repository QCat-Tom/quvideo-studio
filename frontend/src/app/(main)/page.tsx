"use client";

import { useEffect, useMemo, useState } from "react";
import { CategoryTabs } from "@/components/CategoryTabs";
import { EmptyState } from "@/components/EmptyState";
import { ErrorState } from "@/components/ErrorState";
import { TemplateCardSkeleton } from "@/components/Skeleton";
import { TemplateCard } from "@/components/TemplateCard";
import { apiFetch, isApiError } from "@/lib/api";
import type { TemplateCategory, TemplateListResponse, TemplateSummary } from "@/lib/types";

type LoadStatus = "loading" | "success" | "error";

const SKELETON_COUNT = 8;

export default function TemplateListPage() {
  const [categories, setCategories] = useState<TemplateCategory[]>([]);
  const [templates, setTemplates] = useState<TemplateSummary[]>([]);
  const [activeCategory, setActiveCategory] = useState("all");
  const [status, setStatus] = useState<LoadStatus>("loading");
  const [errorMessage, setErrorMessage] = useState("");
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    const query = activeCategory === "all" ? "" : `?category=${encodeURIComponent(activeCategory)}`;

    setStatus("loading");
    setErrorMessage("");

    apiFetch<TemplateListResponse>(`/api/templates${query}`, { signal: controller.signal })
      .then((data) => {
        setCategories(data.categories);
        setTemplates(data.templates);
        setStatus("success");
      })
      .catch((error: unknown) => {
        if (error instanceof DOMException && error.name === "AbortError") {
          return;
        }
        setErrorMessage(isApiError(error) ? error.message : "模板加载失败，请稍后重试");
        setStatus("error");
      });

    return () => controller.abort();
  }, [activeCategory, reloadKey]);

  const categoryNames = useMemo(
    () => new Map(categories.map((category) => [category.code, category.name])),
    [categories],
  );

  return (
    <section>
      <div className="mb-6">
        <h1 className="text-2xl font-semibold text-ink">制作模板</h1>
        <p className="mt-1.5 text-sm text-muted">选择一个模板，上传素材即可生成作品</p>
      </div>

      <div className="mb-6">
        <CategoryTabs categories={categories} activeCategory={activeCategory} onChange={setActiveCategory} />
      </div>

      {status === "loading" ? (
        <div role="status" aria-label="正在加载模板" className="grid grid-cols-2 gap-4 lg:grid-cols-3 xl:grid-cols-4">
          <span className="sr-only">正在加载模板…</span>
          {Array.from({ length: SKELETON_COUNT }, (_, index) => (
            <TemplateCardSkeleton key={index} />
          ))}
        </div>
      ) : null}

      {status === "error" ? (
        <ErrorState message={errorMessage} onRetry={() => setReloadKey((key) => key + 1)} />
      ) : null}

      {status === "success" && templates.length === 0 ? (
        <EmptyState title="该分类下暂无模板" description="换一个分类看看，或稍后重新加载。" />
      ) : null}

      {status === "success" && templates.length > 0 ? (
        <div className="grid grid-cols-2 gap-4 lg:grid-cols-3 xl:grid-cols-4">
          {templates.map((template) => (
            <TemplateCard
              key={template.id}
              template={template}
              categoryName={categoryNames.get(template.category) ?? template.category}
            />
          ))}
        </div>
      ) : null}

      {status === "success" && templates.length > 0 ? (
        <p className="mt-6 text-xs text-muted">共 {templates.length} 个模板</p>
      ) : null}

    </section>
  );
}
