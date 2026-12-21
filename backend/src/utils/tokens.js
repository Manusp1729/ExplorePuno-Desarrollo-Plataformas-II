const crypto = require('node:crypto');
const jwt = require('jsonwebtoken');

function firmarToken(usuario, { secreto, expiraEn }) {
  const jti = crypto.randomUUID();
  const token = jwt.sign({ sub: String(usuario.id), rol: usuario.rol }, secreto, { expiresIn: expiraEn, jwtid: jti });
  const { exp } = jwt.decode(token);
  return { token, expiraEn: new Date(exp * 1000).toISOString() };
}

// Devuelve el contenido del token o null si es inválido o venció.
function verificarToken(token, secreto) {
  try {
    return jwt.verify(token, secreto);
  } catch {
    return null;
  }
}

// Clave temporal legible para dictarla: 10 caracteres sin letras que se confundan (0/O, 1/l).
function generarClaveTemporal() {
  const letras = 'ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz';
  const digitos = '23456789';
  const todos = letras + digitos;
  const elegir = (conjunto) => conjunto[crypto.randomInt(conjunto.length)];
  const caracteres = [elegir(letras), elegir(digitos)];
  while (caracteres.length < 10) caracteres.push(elegir(todos));
  for (let i = caracteres.length - 1; i > 0; i -= 1) {
    const j = crypto.randomInt(i + 1);
    [caracteres[i], caracteres[j]] = [caracteres[j], caracteres[i]];
  }
  return caracteres.join('');
}

module.exports = { firmarToken, verificarToken, generarClaveTemporal };
