import logging

from shared.logger import get_logger
from shared.paths import logs_dir


def test_logger_writes_file():
    logger = get_logger("test_s0")
    logger.info("骨架日志验证")
    log_file = logs_dir() / "test_s0.log"
    assert log_file.exists()
    assert "骨架日志验证" in log_file.read_text(encoding="utf-8")


def test_logger_reuses_same_instance_and_handlers():
    first = get_logger("test_s0")
    before = len(first.handlers)
    second = get_logger("test_s0")
    assert first is second
    assert len(second.handlers) == before
    assert any(isinstance(h, logging.FileHandler) for h in second.handlers)
