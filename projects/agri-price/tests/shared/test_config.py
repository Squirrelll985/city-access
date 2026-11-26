from shared.config import get_config, get_settings


def test_settings_read_env_file():
    s = get_settings()
    assert s.env == "local"
    assert s.mysql.host == "127.0.0.1"
    assert s.mysql.port == 3307
    assert s.mysql.database == "agri"
    assert s.data_root.name == "data"
    assert s.data_root.is_absolute()


def test_mysql_url_is_sqlalchemy_style():
    url = get_settings().mysql.url
    assert url.startswith("mysql+pymysql://")
    assert url.endswith("/agri?charset=utf8mb4")


def test_settings_are_cached():
    assert get_settings() is get_settings()


def test_config_yaml_values():
    cfg = get_config()
    assert cfg["gen"]["seed"] == 42
    assert cfg["gen"]["dirty_rate"] == 0.05
    assert cfg["dwd"]["iqr_factor"] == 1.5
    assert cfg["spark"]["master"] == "local[*]"
