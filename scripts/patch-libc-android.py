#!/usr/bin/env python3
"""Patch modernc.org/libc on linux/amd64 to use newfstatat instead of lstat/stat.

Android's x86_64 seccomp policy (API 33 emulator) kills raw lstat/stat syscalls
with SIGSYS, which crashes the Go SDK on startup. bionic itself uses
newfstatat, so route modernc's wrappers through it as well.
"""
import os
import stat
import subprocess
import sys
from pathlib import Path


def module_dir() -> Path:
    root = Path(sys.argv[1]) if len(sys.argv) > 1 else Path.cwd()
    out = subprocess.check_output(
        ["go", "list", "-m", "-f", "{{.Dir}}", "modernc.org/libc"],
        cwd=root, text=True,
    ).strip()
    return Path(out)


def make_writable(path: Path) -> None:
    os.chmod(path, os.stat(path).st_mode | stat.S_IWRITE)


def patch_simple(path: Path) -> bool:
    src = path.read_text(encoding="utf-8")
    lstat_old = "unix.Syscall(unix.SYS_LSTAT, pathname, statbuf, 0)"
    lstat_new = (
        "unix.Syscall6(unix.SYS_NEWFSTATAT, uintptr(unix.AT_FDCWD), pathname, "
        "statbuf, unix.AT_SYMLINK_NOFOLLOW, 0, 0)"
    )
    stat_old = "unix.Syscall(unix.SYS_STAT, pathname, statbuf, 0)"
    stat_new = (
        "unix.Syscall6(unix.SYS_NEWFSTATAT, uintptr(unix.AT_FDCWD), pathname, "
        "statbuf, 0, 0, 0)"
    )
    if lstat_old not in src and stat_old not in src:
        return False
    src = src.replace(lstat_old, lstat_new).replace(stat_old, stat_new)
    make_writable(path)
    path.write_text(src, encoding="utf-8")
    return True


def patch_ccgo(path: Path) -> bool:
    src = path.read_text(encoding="utf-8")
    old_block = """\t\tif (fd == -int32(100) || int32(**(**int8)(__ccgo_up(path))) == int32('/')) && flag == int32(AT_SYMLINK_NOFOLLOW) {
\t\t\tret = int32(X__syscall2(tls, int64(SYS_lstat), int64(path), int64(bp)))
\t\t} else {
\t\t\tif (fd == -int32(100) || int32(**(**int8)(__ccgo_up(path))) == int32('/')) && !(flag != 0) {
\t\t\t\tret = int32(X__syscall2(tls, int64(SYS_stat), int64(path), int64(bp)))
\t\t\t} else {
\t\t\t\tret = int32(X__syscall4(tls, int64(SYS_newfstatat), int64(fd), int64(path), int64(bp), int64(flag)))
\t\t\t}
\t\t}"""
    new_block = (
        "\t\tret = int32(X__syscall4(tls, int64(SYS_newfstatat), "
        "int64(fd), int64(path), int64(bp), int64(flag)))"
    )
    fallback_old = (
        "ret = int32(X__syscall2(tls, int64(SYS_stat), int64(bp+144), int64(bp)))"
    )
    fallback_new = (
        "ret = int32(X__syscall4(tls, int64(SYS_newfstatat), int64(-int32(100)), "
        "int64(bp+144), int64(bp), 0))"
    )
    changed = False
    if old_block in src:
        src = src.replace(old_block, new_block)
        changed = True
    if fallback_old in src:
        src = src.replace(fallback_old, fallback_new)
        changed = True

    # Android x86_64 seccomp also blocks legacy path syscalls; route them to *at variants.
    replacements = {
        "X__syscall1(tls, int64(SYS_unlink), int64(path))":
            "X__syscall3(tls, int64(SYS_unlinkat), int64(-int32(100)), int64(path), 0)",
        "X__syscall1(tls, int64(SYS_unlink), int64(bp))":
            "X__syscall3(tls, int64(SYS_unlinkat), int64(-int32(100)), int64(bp), 0)",
        "X__syscall1(tls, int64(SYS_rmdir), int64(path))":
            "X__syscall3(tls, int64(SYS_unlinkat), int64(-int32(100)), int64(path), 512)",
        "X__syscall2(tls, int64(SYS_mkdir), int64(path), Int64FromUint32(mode))":
            "X__syscall3(tls, int64(SYS_mkdirat), int64(-int32(100)), int64(path), Int64FromUint32(mode))",
        "X__syscall2(tls, int64(SYS_rename), int64(old), int64(new1))":
            "X__syscall4(tls, int64(SYS_renameat), int64(-int32(100)), int64(old), int64(-int32(100)), int64(new1))",
        "X__syscall2(tls, int64(SYS_link), int64(existing), int64(new1))":
            "X__syscall5(tls, int64(SYS_linkat), int64(-int32(100)), int64(existing), int64(-int32(100)), int64(new1), 0)",
        "X__syscall2(tls, int64(SYS_symlink), int64(existing), int64(new1))":
            "X__syscall3(tls, int64(SYS_symlinkat), int64(existing), int64(-int32(100)), int64(new1))",
        "X__syscall2(tls, int64(SYS_chmod), int64(path), Int64FromUint32(mode))":
            "X__syscall4(tls, int64(SYS_fchmodat), int64(-int32(100)), int64(path), Int64FromUint32(mode), 0)",
        "X__syscall2(tls, int64(SYS_chmod), int64(bp), Int64FromUint32(mode))":
            "X__syscall4(tls, int64(SYS_fchmodat), int64(-int32(100)), int64(bp), Int64FromUint32(mode), 0)",
        "X__syscall3(tls, int64(SYS_chown), int64(path), Int64FromUint32(uid), Int64FromUint32(gid))":
            "X__syscall5(tls, int64(SYS_fchownat), int64(-int32(100)), int64(path), Int64FromUint32(uid), Int64FromUint32(gid), 0)",
        "X__syscall3(tls, int64(SYS_chown), int64(bp), Int64FromUint32(uid), Int64FromUint32(gid))":
            "X__syscall5(tls, int64(SYS_fchownat), int64(-int32(100)), int64(bp), Int64FromUint32(uid), Int64FromUint32(gid), 0)",
        "X__syscall3(tls, int64(SYS_lchown), int64(path), Int64FromUint32(uid), Int64FromUint32(gid))":
            "X__syscall5(tls, int64(SYS_fchownat), int64(-int32(100)), int64(path), Int64FromUint32(uid), Int64FromUint32(gid), 256)",
        "X__syscall2(tls, int64(SYS_access), int64(filename), int64(amode))":
            "X__syscall4(tls, int64(SYS_faccessat), int64(-int32(100)), int64(filename), int64(amode), 0)",
    }
    for old, new in replacements.items():
        if old in src:
            src = src.replace(old, new)
            changed = True
    if changed:
        make_writable(path)
        path.write_text(src, encoding="utf-8")
    return changed


def main() -> int:
    root = module_dir()
    changed = False
    simple = root / "libc_linux_amd64.go"
    if simple.exists():
        changed |= patch_simple(simple)
    ccgo = root / "ccgo_linux_amd64.go"
    if ccgo.exists():
        changed |= patch_ccgo(ccgo)
    print("patched modernc.org/libc" if changed else "modernc.org/libc already patched")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
