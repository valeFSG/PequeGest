// =====================================================================
// PequeGest - MongoDB: base jardin_bd, colección fichas_ninos
// Modelo DOCUMENTAL: cada niño tiene UNA ficha con datos de salud,
// contactos de emergencia, personas autorizadas para retirarlo y
// observaciones diarias de las educadoras. Esa información es variable
// (un niño puede tener 0 o 5 alergias, 1 o 4 contactos...), por eso se
// guarda embebida en un documento en vez de en varias tablas relacionales.
// id_nino enlaza la ficha con la tabla NINO de Oracle.
//
// Ejecutar en mongosh o en el "Mongosh" de MongoDB Compass / Atlas:
//   mongosh "<cadena de conexión Atlas>" --file fichas_ninos.js
// =====================================================================

use("jardin_bd");

// ---------------------------------------------------------------------
// Creación de la colección con validación de esquema ($jsonSchema)
// ---------------------------------------------------------------------
db.fichas_ninos.drop();
db.createCollection("fichas_ninos", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["idNino", "nombre", "nivel", "contactosEmergencia"],
      properties: {
        idNino: { bsonType: "number", description: "id del niño en Oracle (NINO.ID_NINO)" },
        nombre: { bsonType: "string" },
        nivel: { bsonType: "string" },
        salud: {
          bsonType: "object",
          properties: {
            alergias: { bsonType: "array", items: { bsonType: "string" } },
            condiciones: { bsonType: "array", items: { bsonType: "string" } },
            grupoSanguineo: { bsonType: "string" }
          }
        },
        contactosEmergencia: {
          bsonType: "array",
          minItems: 1,
          items: {
            bsonType: "object",
            required: ["nombre", "telefono"],
            properties: {
              nombre: { bsonType: "string" },
              parentesco: { bsonType: "string" },
              telefono: { bsonType: "string" }
            }
          }
        },
        autorizadosRetiro: { bsonType: "array", items: { bsonType: "string" } },
        observaciones: {
          bsonType: "array",
          items: {
            bsonType: "object",
            required: ["fecha", "tipo", "texto"],
            properties: {
              fecha: { bsonType: "date" },
              educadora: { bsonType: "string" },
              tipo: { enum: ["ALIMENTACION", "SUENO", "SALUD", "CONDUCTA", "APRENDIZAJE"] },
              texto: { bsonType: "string" }
            }
          }
        }
      }
    }
  }
});

db.fichas_ninos.createIndex({ idNino: 1 }, { unique: true });
db.fichas_ninos.createIndex({ "salud.alergias": 1 });

// =====================================================================
// C - CREATE
// =====================================================================
db.fichas_ninos.insertOne({
  idNino: 1,
  nombre: "Emilia Muñoz",
  nivel: "Sala Cuna Menor",
  salud: { alergias: ["Proteína de leche de vaca"], condiciones: [], grupoSanguineo: "O+" },
  contactosEmergencia: [
    { nombre: "Carolina Muñoz Soto", parentesco: "Madre", telefono: "+56911111111" },
    { nombre: "Luis Muñoz", parentesco: "Abuelo", telefono: "+56912121212" }
  ],
  autorizadosRetiro: ["Carolina Muñoz Soto", "Luis Muñoz"],
  observaciones: [
    { fecha: new Date("2026-11-03"), educadora: "Tía Marcela", tipo: "ALIMENTACION", texto: "Recibe fórmula especial sin lactosa." }
  ]
});

db.fichas_ninos.insertMany([
  {
    idNino: 5,
    nombre: "Florencia Low",
    nivel: "Sala Cuna Mayor",
    salud: { alergias: [], condiciones: ["Bronquitis obstructiva recurrente"], grupoSanguineo: "A+" },
    contactosEmergencia: [{ nombre: "Francisca Low Andrade", parentesco: "Madre", telefono: "+56955555555" }],
    autorizadosRetiro: ["Francisca Low Andrade"],
    observaciones: [
      { fecha: new Date("2026-11-10"), educadora: "Tía Paola", tipo: "SALUD", texto: "Faltó por cuadro respiratorio, trae certificado." }
    ]
  },
  {
    idNino: 10,
    nombre: "Bastián Ojeda",
    nivel: "Medio Menor",
    salud: { alergias: ["Maní", "Frutos secos"], condiciones: [], grupoSanguineo: "B+" },
    contactosEmergencia: [{ nombre: "Valeria Ojeda Pérez", parentesco: "Madre", telefono: "+56910101010" }],
    autorizadosRetiro: ["Valeria Ojeda Pérez"],
    observaciones: []
  },
  {
    idNino: 16,
    nombre: "Lucas Vargas",
    nivel: "Medio Mayor",
    salud: { alergias: [], condiciones: [], grupoSanguineo: "O-" },
    contactosEmergencia: [
      { nombre: "Pedro Vargas Oyarzún", parentesco: "Padre", telefono: "+56922222222" },
      { nombre: "Rosa Oyarzún", parentesco: "Abuela", telefono: "+56923232323" }
    ],
    autorizadosRetiro: ["Pedro Vargas Oyarzún", "Rosa Oyarzún"],
    observaciones: [
      { fecha: new Date("2026-11-18"), educadora: "Tía Andrea", tipo: "APRENDIZAJE", texto: "Reconoce colores primarios y cuenta hasta 10." }
    ]
  },
  {
    idNino: 19,
    nombre: "Renata Haro",
    nivel: "Medio Mayor",
    salud: { alergias: ["Penicilina"], condiciones: [], grupoSanguineo: "AB+" },
    contactosEmergencia: [{ nombre: "Nicolás Haro Bórquez", parentesco: "Padre", telefono: "+56999999999" }],
    autorizadosRetiro: ["Nicolás Haro Bórquez"],
    observaciones: []
  }
]);

// =====================================================================
// R - READ
// =====================================================================
// Todas las fichas (solo algunos campos)
printjson(db.fichas_ninos.find({}, { _id: 0, idNino: 1, nombre: 1, nivel: 1 }).toArray());

// Ficha de un niño específico (lo que usa la app al abrir el detalle)
printjson(db.fichas_ninos.findOne({ idNino: 10 }));

// Niños con alguna alergia registrada (para la cocina del jardín)
printjson(db.fichas_ninos.find(
  { "salud.alergias.0": { $exists: true } },
  { _id: 0, nombre: 1, nivel: 1, "salud.alergias": 1 }
).toArray());

// Niños alérgicos al maní
printjson(db.fichas_ninos.find({ "salud.alergias": "Maní" }, { _id: 0, nombre: 1 }).toArray());

// Cantidad de observaciones por tipo (agregación)
printjson(db.fichas_ninos.aggregate([
  { $unwind: "$observaciones" },
  { $group: { _id: "$observaciones.tipo", total: { $sum: 1 } } },
  { $sort: { total: -1 } }
]).toArray());

// =====================================================================
// U - UPDATE
// =====================================================================
// Agregar una alergia sin duplicarla
db.fichas_ninos.updateOne({ idNino: 19 }, { $addToSet: { "salud.alergias": "Huevo" } });

// Agregar un contacto de emergencia
db.fichas_ninos.updateOne(
  { idNino: 10 },
  { $push: { contactosEmergencia: { nombre: "Ana Pérez", parentesco: "Abuela", telefono: "+56931313131" } } }
);

// Registrar una observación diaria
db.fichas_ninos.updateOne(
  { idNino: 10 },
  { $push: { observaciones: { fecha: new Date(), educadora: "Tía Andrea", tipo: "SUENO", texto: "Durmió siesta de 1 hora." } } }
);

// Cambiar de nivel a varios niños (updateMany)
db.fichas_ninos.updateMany({ nivel: "Medio Menor" }, { $set: { nivel: "Medio Mayor" } });

// =====================================================================
// D - DELETE
// =====================================================================
// Quitar una persona autorizada para retirar al niño
db.fichas_ninos.updateOne({ idNino: 16 }, { $pull: { autorizadosRetiro: "Rosa Oyarzún" } });

// Eliminar la ficha de un niño retirado
db.fichas_ninos.deleteOne({ idNino: 5 });

// Verificación final
print("Fichas en la colección: " + db.fichas_ninos.countDocuments());
