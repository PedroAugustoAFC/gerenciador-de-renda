# models.py
from sqlalchemy import (
    Column, Integer, String, Date, DateTime, Boolean, ForeignKey, Numeric, Text, func, text
)
from sqlalchemy.orm import relationship, declarative_base

Base = declarative_base()

class Usuario(Base):
    __tablename__ = "usuarios"

    id_usuario = Column(Integer, primary_key=True, autoincrement=True)
    nome = Column(String(255), nullable=False)
    email = Column(String(255), nullable=False, unique=True)
    senha = Column(String(255), nullable=False)
    celular = Column(String(50), nullable=True)
    criado_em = Column(DateTime, nullable=False, server_default=text('CURRENT_TIMESTAMP'))

    despesas = relationship("Despesa", back_populates="usuario", cascade="all, delete-orphan")
    receitas = relationship("Receita", back_populates="usuario", cascade="all, delete-orphan")
    metas = relationship("Meta", back_populates="usuario", cascade="all, delete-orphan")

class Despesa(Base):
    __tablename__ = "despesas"

    id_despesa = Column(Integer, primary_key=True, autoincrement=True)
    usuario_id = Column(Integer, ForeignKey("usuarios.id_usuario", ondelete="CASCADE"), nullable=False)
    valor = Column(Numeric(12, 2), nullable=False)   # precisao/escala ajustável
    data = Column(Date, nullable=False)
    categoria = Column(String(100), nullable=False)
    descricao = Column(Text, nullable=True)
    recorrente = Column(Boolean, nullable=False, server_default=text('false'))
    frequencia = Column(String(50), nullable=True)

    usuario = relationship("Usuario", back_populates="despesas")

class Receita(Base):
    __tablename__ = "receitas"

    id_receita = Column(Integer, primary_key=True, autoincrement=True)
    usuario_id = Column(Integer, ForeignKey("usuarios.id_usuario", ondelete="CASCADE"), nullable=False)
    valor = Column(Numeric(12, 2), nullable=False)
    data = Column(Date, nullable=False)
    categoria = Column(String(100), nullable=False)
    descricao = Column(Text, nullable=True)
    recorrente = Column(Boolean, nullable=False, server_default=text('false'))
    frequencia = Column(String(50), nullable=True)

    usuario = relationship("Usuario", back_populates="receitas")

class Meta(Base):
    __tablename__ = "metas"

    id_meta = Column(Integer, primary_key=True, autoincrement=True)
    usuario_id = Column(Integer, ForeignKey("usuarios.id_usuario", ondelete="CASCADE"), nullable=False)
    nome_meta = Column(String(255), nullable=False)
    valor_alvo = Column(Numeric(14, 2), nullable=False)
    valor_inicial = Column(Numeric(14, 2), nullable=False, server_default=text('0'))
    data_prazo = Column(Date, nullable=True)
    status = Column(Boolean, nullable=False, server_default=text('false'))  # 0/false = não alcançado
    criado_em = Column(DateTime, nullable=False, server_default=text('CURRENT_TIMESTAMP'))
    valor_acumulado = Column(Numeric(14, 2), nullable=False, server_default=text('0'))

    usuario = relationship("Usuario", back_populates="metas")
