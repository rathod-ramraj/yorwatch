import { cn } from '@/lib/utils';

export interface NewBadgeProps {
  className?: string;
  size?: 'sm' | 'md';
  variant?: 'new' | 'new-episode' | 'ott-release';
  label?: string;
}

export function NewBadge({ className, size = 'sm', variant = 'new', label }: NewBadgeProps) {
  let defaultText = 'NEW';
  if (variant === 'new-episode') {
    defaultText = 'NEW EPISODE';
  } else if (variant === 'ott-release') {
    defaultText = 'OTT RELEASE';
  }

  const text = label || defaultText;

  return (
    <span
      className={cn(
        'inline-flex items-center justify-center font-bold tracking-wider uppercase rounded-md text-white bg-primary shadow-md shadow-black/50 border border-white/20 backdrop-blur-sm select-none',
        size === 'sm' ? 'px-1.5 py-0.5 text-[9px] md:text-[10px]' : 'px-2 py-0.5 text-xs',
        className
      )}
    >
      {text}
    </span>
  );
}

