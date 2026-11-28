import React, { useEffect, useMemo, useState } from 'react';
import { Check, Copy, FileCode2, Search } from 'lucide-react';

interface ProjectFileNode {
  path: string;
  name: string;
  sizeBytes: number;
  lines: number;
  category: string;
}

type RootTarget = 'android' | 'mobile-os';

export const ProjectExplorer: React.FC = () => {
  const [rootTarget, setRootTarget] = useState<RootTarget>('android');
  const [files, setFiles] = useState<ProjectFileNode[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState('');
  const [categoryFilter, setCategoryFilter] = useState<string>('All');
  const [selectedPath, setSelectedPath] = useState<string>('app/src/main/java/com/tawfiq/app/MainActivity.kt');
  const [fileContent, setFileContent] = useState<string>('');
  const [loadingFile, setLoadingFile] = useState(false);
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    setCategoryFilter('All');
    fetch(`/api/project/tree?root=${encodeURIComponent(rootTarget)}`)
      .then((res) => res.json())
      .then((data) => {
        if (!active) return;
        const loaded: ProjectFileNode[] = data.files ?? [];
        setFiles(loaded);
        if (rootTarget === 'mobile-os') {
          setSelectedPath(loaded.find((f) => f.path === 'README.md')?.path ?? loaded[0]?.path ?? '');
        } else {
          setSelectedPath('app/src/main/java/com/tawfiq/app/MainActivity.kt');
        }
        setLoading(false);
      })
      .catch(() => {
        if (!active) return;
        setError(`Unable to load /${rootTarget} project tree from backend.`);
        setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [rootTarget]);

  useEffect(() => {
    if (!selectedPath) return;
    let active = true;
    setLoadingFile(true);
    fetch(
      `/api/project/file?root=${encodeURIComponent(rootTarget)}&path=${encodeURIComponent(selectedPath)}`
    )
      .then((res) => res.json())
      .then((data) => {
        if (!active) return;
        setFileContent(data.content ?? '');
        setLoadingFile(false);
      })
      .catch(() => {
        if (!active) return;
        setFileContent('Error reading file.');
        setLoadingFile(false);
      });
    return () => {
      active = false;
    };
  }, [rootTarget, selectedPath]);

  const categories =
    rootTarget === 'android'
      ? ['All', 'Kotlin Source', 'Gradle & Build', 'Manifest & Resources', 'Tests', 'Documentation']
      : ['All', 'Mobile OS Config', 'Gradle & Build', 'Documentation'];

  const filteredFiles = useMemo(() => {
    return files.filter((f) => {
      const matchesCat = categoryFilter === 'All' || f.category === categoryFilter;
      const matchesQuery =
        !search.trim() || f.path.toLowerCase().includes(search.trim().toLowerCase());
      return matchesCat && matchesQuery;
    });
  }, [files, categoryFilter, search]);

  const handleCopy = () => {
    navigator.clipboard?.writeText(fileContent);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="inline-flex rounded-lg border border-[#243040] bg-[#121820] p-1">
          <button
            type="button"
            onClick={() => setRootTarget('android')}
            className={`rounded-md px-3.5 py-1.5 text-xs font-medium transition-colors ${
              rootTarget === 'android' ? 'bg-cyan-500 text-slate-950 font-semibold' : 'text-slate-300 hover:text-white'
            }`}
          >
            TAWFIQ Android App (/android)
          </button>
          <button
            type="button"
            onClick={() => setRootTarget('mobile-os')}
            className={`rounded-md px-3.5 py-1.5 text-xs font-medium transition-colors ${
              rootTarget === 'mobile-os' ? 'bg-cyan-500 text-slate-950 font-semibold' : 'text-slate-300 hover:text-white'
            }`}
          >
            TAWFIQ Mobile Linux OS (/mobile-os)
          </button>
        </div>

        <a
          href={`/api/project/download?target=${rootTarget}`}
          className="rounded-lg border border-[#243040] bg-[#121820] px-3 py-2 text-xs font-medium text-cyan-300 hover:border-cyan-500/50 transition-colors"
        >
          Download /{rootTarget} (.zip)
        </a>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex flex-wrap items-center gap-1 rounded-lg border border-[#243040] bg-[#121820] p-1">
          {categories.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setCategoryFilter(cat)}
              className={`rounded-md px-3 py-1.5 text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                categoryFilter === cat
                  ? 'bg-cyan-500/20 text-cyan-300'
                  : 'text-slate-400 hover:text-slate-200'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>

        <div className="relative w-full sm:w-72">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-500" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Filter file path..."
            className="w-full rounded-lg border border-[#243040] bg-[#121820] py-2 pl-9 pr-3 text-xs text-slate-100 placeholder:text-slate-500 focus:border-cyan-500 focus:outline-none"
          />
        </div>
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-12">
        {/* File Tree */}
        <div className="lg:col-span-4 rounded-xl border border-[#243040] bg-[#121820] p-3 h-[640px] overflow-y-auto">
          {loading ? (
            <div className="p-4 text-xs text-slate-400">Loading Android Studio files...</div>
          ) : error ? (
            <div className="p-4 text-xs text-rose-400">{error}</div>
          ) : filteredFiles.length === 0 ? (
            <div className="p-4 text-xs text-slate-400">No matching files found.</div>
          ) : (
            <div className="space-y-1">
              {filteredFiles.map((file) => (
                <button
                  key={file.path}
                  type="button"
                  onClick={() => setSelectedPath(file.path)}
                  className={`w-full rounded-lg px-2.5 py-2 text-left transition-colors flex items-center justify-between gap-2 ${
                    selectedPath === file.path
                      ? 'bg-cyan-500/15 text-cyan-300'
                      : 'text-slate-300 hover:bg-[#19222E]'
                  }`}
                >
                  <div className="min-w-0 flex items-center gap-2">
                    <FileCode2 className="h-3.5 w-3.5 shrink-0 text-slate-400" />
                    <span className="truncate font-mono text-xs">{file.path}</span>
                  </div>
                  <span className="font-mono text-[11px] text-slate-500 tabular-nums shrink-0">
                    {file.lines}L
                  </span>
                </button>
              ))}
            </div>
          )}
        </div>

        {/* Source Viewer */}
        <div className="lg:col-span-8 rounded-xl border border-[#243040] bg-[#0D1218] flex flex-col h-[640px]">
          <div className="flex items-center justify-between border-b border-[#243040] bg-[#121820] px-4 py-3 rounded-t-xl">
            <span className="font-mono text-xs text-slate-200 truncate">{selectedPath}</span>
            <button
              type="button"
              onClick={handleCopy}
              className="inline-flex items-center gap-1.5 rounded-md border border-[#243040] bg-[#0B0F14] px-3 py-1.5 text-xs font-medium text-slate-200 hover:border-cyan-500/50 shrink-0"
            >
              {copied ? <Check className="h-3.5 w-3.5 text-emerald-400" /> : <Copy className="h-3.5 w-3.5" />}
              {copied ? 'Copied' : 'Copy File'}
            </button>
          </div>
          <pre className="flex-1 overflow-auto p-4 font-mono text-xs leading-relaxed text-slate-200">
            {loadingFile ? 'Loading file contents...' : fileContent}
          </pre>
        </div>
      </div>
    </div>
  );
};
