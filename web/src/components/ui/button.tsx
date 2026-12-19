import * as React from "react";
import { Slot } from "@radix-ui/react-slot";
import { cva, type VariantProps } from "class-variance-authority";
import { cn } from "@/lib/utils";

const buttonVariants = cva(
  "inline-flex items-center justify-center gap-1.5 whitespace-nowrap text-[13px] font-medium transition-[transform,background-color,border-color] active:scale-[0.98] disabled:pointer-events-none disabled:opacity-40 focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-[#F8FAFC]/70 focus-visible:ring-offset-2 focus-visible:ring-offset-[#07080A]",
  {
    variants: {
      variant: {
        primary:
          "bg-[#F8FAFC] text-[#07080A] hover:bg-white font-semibold shadow-[inset_0_1px_0_rgba(255,255,255,0.9)]",
        glass: "hud-glass text-[#F8FAFC] hover:border-white/20",
        surface:
          "surface text-[#F8FAFC] hover:border-white/20 hover:bg-[#171A21]",
        ghost: "text-[#8A909E] hover:text-[#F8FAFC]",
        destructive:
          "border border-[#EF4444]/30 text-[#EF4444] hover:bg-[#EF4444]/10",
      },
      size: {
        default: "h-10 px-4 rounded-[8px]",
        sm: "h-8 px-3 rounded-[6px] text-xs",
        pill: "h-9 px-4 rounded-full text-xs font-semibold",
        icon: "h-9 w-9 rounded-[8px] p-0",
      },
    },
    defaultVariants: {
      variant: "surface",
      size: "default",
    },
  }
);

export interface ButtonProps
  extends React.ButtonHTMLAttributes<HTMLButtonElement>,
    VariantProps<typeof buttonVariants> {
  asChild?: boolean;
}

const Button = React.forwardRef<HTMLButtonElement, ButtonProps>(
  ({ className, variant, size, asChild = false, ...props }, ref) => {
    const Comp = asChild ? Slot : "button";
    return (
      <Comp
        className={cn(buttonVariants({ variant, size, className }))}
        ref={ref}
        {...props}
      />
    );
  }
);
Button.displayName = "Button";

export { Button, buttonVariants };
