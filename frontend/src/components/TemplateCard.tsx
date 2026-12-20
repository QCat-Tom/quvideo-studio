"use client";

import Image from "next/image";
import Link from "next/link";
import { useState } from "react";
import type { TemplateSummary } from "@/lib/types";

interface TemplateCardProps {
  template: TemplateSummary;
  categoryName: string;
}

export function TemplateCard({ template, categoryName }: TemplateCardProps) {
  const [imageFailed, setImageFailed] = useState(false);

  return (
    <Link
      href={`/templates/${template.id}`}
      className="group block overflow-hidden rounded-card border border-line bg-surface transition-colors hover:bg-surface-hover focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand"
    >
      <div className="relative aspect-[4/3] w-full overflow-hidden bg-surface-hover">
        {imageFailed ? (
          <span className="absolute inset-0 grid place-items-center text-xs text-muted">封面加载失败</span>
        ) : (
          <Image
            src={template.coverUrl}
            alt={`${template.title}模板封面`}
            fill
            sizes="(max-width: 640px) 50vw, (max-width: 1024px) 33vw, 25vw"
            className="object-cover transition-transform duration-300 group-hover:scale-[1.03]"
            onError={() => setImageFailed(true)}
          />
        )}
        <div className="pointer-events-none absolute inset-x-0 bottom-0 h-20 bg-linear-to-t from-black/80 to-transparent" />
        <p className="absolute inset-x-0 bottom-0 truncate p-3 text-sm font-medium text-white">{template.title}</p>
      </div>
      <div className="flex items-center justify-between gap-2 px-3.5 py-3 text-xs text-muted">
        <span>{categoryName}</span>
        <span>{template.requiredImageCount} 张素材</span>
      </div>
    </Link>
  );
}
