import { useEffect } from 'react';

export const useDevToolsProtection = () => {
  useEffect(() => {
    // ❌ REMOVED: Early detection (causes false positives on M1)
    // Only use later, more reliable detection methods

    const handleKeyDown = (e: KeyboardEvent) => {
      if (
        e.key === 'F12' ||
        (e.ctrlKey && e.shiftKey && ['I', 'J', 'C', 'K'].includes(e.key)) ||
        (e.metaKey && e.shiftKey && ['I', 'J', 'C', 'K'].includes(e.key)) ||
        ((e.ctrlKey || e.metaKey) && e.key === 'u')
      ) {
        e.preventDefault();
        e.stopPropagation();
      }
    };

    const handleContextMenu = (e: MouseEvent) => {
      e.preventDefault();
      e.stopPropagation();
    };

    const handleCopy = (e: Event) => {
      e.preventDefault();
    };

    document.addEventListener('keydown', handleKeyDown, true);
    document.addEventListener('contextmenu', handleContextMenu, true);
    document.addEventListener('copy', handleCopy, true);
    document.addEventListener('cut', handleCopy, true);
    document.addEventListener('paste', handleCopy, true);
    document.addEventListener('selectstart', handleCopy, true);

    // ✅ Only size detection (reliable on M1)
    const devToolsCheck = setInterval(() => {
      if (
        window.outerHeight - window.innerHeight > 200 ||
        window.outerWidth - window.innerWidth > 200
      ) {
        document.body.innerHTML = '';
        window.location.href = 'about:blank';
      }
    }, 500);

    // ✅ Debugger detection with higher threshold for M1
    const debuggerCheck = setInterval(() => {
      const before = performance.now();
      debugger;
      const after = performance.now();
      if (after - before > 150) { // Increased from 50 to 150 for M1
        window.location.href = 'about:blank';
      }
    }, 1500); // Increased from 1000 to 1500

    console.log = () => { window.location.href = 'about:blank'; };
    console.warn = () => { window.location.href = 'about:blank'; };
    console.error = () => { window.location.href = 'about:blank'; };

    return () => {
      document.removeEventListener('keydown', handleKeyDown, true);
      document.removeEventListener('contextmenu', handleContextMenu, true);
      document.removeEventListener('copy', handleCopy, true);
      document.removeEventListener('cut', handleCopy, true);
      document.removeEventListener('paste', handleCopy, true);
      document.removeEventListener('selectstart', handleCopy, true);
      clearInterval(devToolsCheck);
      clearInterval(debuggerCheck);
    };
  }, []);
};
