package com.chronix.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Texto del pie de los ajustes y de las instrucciones. */
const val CREDITS = "Desarrollado por WikiCode, Adri & Semi 2026"

/**
 * Instrucciones para el usuario: para qué sirve la app, el forzaje y cada ajuste.
 * Mantener al día cuando cambie una función o un ajuste (regla del CLAUDE.md).
 */
@Composable
fun InstructionsScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color.White).windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState()).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Volver", fontSize = 18.sp) }
        }
        Text("Instrucciones", fontSize = 28.sp, color = Color.Black)

        H("Para qué sirve")
        P("Chronix es una herramienta para hacer un efecto de magia. Parece la aplicación de reloj de un móvil, con su cronómetro, pero en realidad te permite decidir con qué centésimas terminan las vueltas.")
        P("El cronómetro funciona de forma totalmente normal: Iniciar, Vuelta, Parar, Reanudar y Restablecer. Las pestañas de abajo (Alarma, Reloj mundial, Temporizador) son solo de adorno y no hacen nada.")

        H("El objetivo del efecto")
        P("Quien mira el cronómetro ve vueltas que terminan en unas centésimas «imposibles de controlar»: por ejemplo 01, 22, 33 y 04, aunque pares el cronómetro cuando quieras. Esas centésimas las eliges tú de antemano.")

        H("Cómo se hace el forzaje")
        P("1. Entra en los ajustes y elige el modo de forzaje y los números (dos cifras cada uno). Hay dos modos, que se explican más abajo.")
        P("2. Con el cronómetro en cero o en pausa, mantén pulsado el botón Restablecer (en algunos diseños, el icono de reiniciar). El móvil vibra: el forzaje queda armado y el cronómetro se pone a cero. No se ve nada en pantalla.")
        P("3. Usa el cronómetro como quieras. El forzaje actúa según el modo elegido.")
        P("4. Cuando el forzaje ya ha actuado todo lo que tenía que hacer, termina solo y el cronómetro vuelve a ser completamente normal. Un Restablecer corto también lo cancela.")
        P("Regla de oro: lo que se fuerza se sustituye siempre por tus números. Lo que no se fuerza nunca viaja atrás: si solo se fuerzan las centésimas, los segundos se quedan en los que estás o pasan al siguiente, pero nunca retroceden.")

        H("Los dos modos de forzaje")
        S("Por vueltas")
        P("Cada vez que pulsas Vuelta se fuerzan las centésimas de esa vuelta con la siguiente cifra de tu lista (vuelta 1, vuelta 2…). Cuando se acaba la lista, las vueltas vuelven a ser normales.")
        S("Cronómetro (al pulsar Parar)")
        P("Las vueltas son normales y no hay lista: el forzaje actúa una sola vez, la primera vez que pulsas Parar tras armarlo. Después puedes seguir parando e iniciando como en cualquier cronómetro: el contador sigue corriendo sobre la misma vuelta, sin reiniciarse, y no se vuelve a forzar.")
        P("• «Solo centésimas»: el contador grande se detiene con las centésimas que escribes. Los minutos y segundos no se fuerzan: se quedan en los que estás o pasan al siguiente.")
        P("• «Contador completo»: escribes minutos, segundos y centésimas y el contador se detiene exactamente en ese tiempo, tal cual, aunque tenga que retroceder.")
        P("En ambos casos la vuelta en curso (el tiempo pequeño bajo el contador) se ajusta sola para que cuadre con las vueltas hechas y el contador.")

        H("Modo PIN: los números se teclean al desbloquear")
        P("En el modo PIN no hace falta escribir la predicción antes: la tecleas delante del público como si desbloquearas tu móvil. La pantalla de bloqueo, el teclado y el escritorio son falsos, hechos con tus propias capturas.")
        S("Cómo se prepara")
        P("1. En los ajustes, «Modo de la app», elige «PIN».")
        P("2. Pulsa «Móvil falso: capturas y cajas» y carga las capturas de tu bloqueo, tu teclado de PIN y tu escritorio, hechas con el mismo móvil.")
        P("3. En «Cajas» de cada pantalla coloca sobre la captura las zonas invisibles: dónde se toca para abrir el teclado, cada tecla (con OK y borrar), los puntos del PIN y, en el escritorio, el icono del reloj.")
        P("4. Si quieres la hora y la fecha reales, añade máscaras. Para que tapen las de la captura, carga también el «fondo limpio»: la misma pantalla sin hora, fecha ni iconos.")
        P("5. En Android, la primera vez que la app se pone a pantalla completa el sistema muestra un aviso: acéptalo antes de actuar, bloqueando una vez como ensayo.")
        S("Durante el efecto")
        P("1. En el cronómetro, mantén pulsada la pestaña «Cronómetro» de abajo: el móvil queda «bloqueado».")
        P("2. Desbloquéalo tecleando los números y pulsando OK. Cualquier PIN desbloquea.")
        P("3. En el escritorio falso, toca el icono del reloj.")
        P("4. El cronómetro funciona normal: puedes hacer una demostración con vueltas reales.")
        P("5. Cuando quieras el efecto, mantén pulsado Restablecer (vibra) y usa el cronómetro: salen tus números.")
        S("Cómo se leen los números")
        P("• Por vueltas: 2 dígitos por vuelta (o 1, se elige en los ajustes). 031292 son las vueltas 03, 12 y 92. Si sobra un dígito, vale como 0 y ese dígito.")
        P("• Cronómetro, solo centésimas: los dos últimos dígitos.")
        P("• Cronómetro, contador completo: minutos, segundos y centésimas. 031292 es 03:12,92.")
        P("Lo tecleado vale hasta que vuelvas a bloquear o cierres la app, y no cambia tus ajustes. Con Magic Friends, lo que mande el ayudante tiene prioridad sobre el PIN. Si pulsas OK sin teclear nada, al armar se usan los números de los ajustes.")
        P("Para entrar en los ajustes desde el móvil falso, mantén pulsada la esquina superior derecha.")

        H("Magic Friends: un ayudante que cambia los números en remoto")
        P("Con Magic Friends, otra persona (tu ayudante) puede cambiar desde su móvil, en directo, los números del forzaje: el modo, las centésimas de cada vuelta, el valor al parar… Tú sigues usando el cronómetro con normalidad. Es opcional: con el interruptor apagado la app no usa internet para nada.")
        S("Cómo se prepara")
        P("1. En los ajustes, apartado «Magic Friends», activa «Usar Magic Friends». Hace falta conexión a internet.")
        P("2. Pulsa «Sesiones», escribe un nombre para la sesión, elige si caduca (sin caducidad, 1 hora, 24 horas o 7 días) y pulsa «Crear sesión». Te sale un código de 6 caracteres.")
        P("3. Dale el código a tu ayudante. Cuando lo use, verás su solicitud en «Solicitudes»: acéptala.")
        P("4. Activa la sesión. Solo puede haber una sesión activa a la vez, así que solo una persona puede cambiar tus ajustes cada vez.")
        S("Qué puede cambiar el ayudante y cómo se combina con tus ajustes")
        P("Solo los ajustes del forzaje (modo, «Forzar las centésimas en», centésimas por vuelta, qué forzar al parar y sus valores). Nunca el aspecto, el icono, el nombre, los tiempos totales ni la pulsación larga.")
        P("Con Magic Friends activado y una sesión activa, vale lo que haya puesto el ayudante y, en lo que no haya tocado nada, lo tuyo. Con Magic Friends desactivado, o sin sesión activa, siempre se usan tus ajustes. Los tuyos nunca se borran ni se pisan.")
        S("Hasta el último instante")
        P("Aunque ya hayas armado el forzaje, el ayudante puede cambiar los números hasta justo antes de que se usen (antes de pulsar Vuelta o Parar). Cuando llega un cambio, el móvil da una vibración suave, distinta de la del armado.")
        S("Sin conexión")
        P("Si se pierde la conexión, la app usa los últimos números recibidos y el efecto no falla. Se reconecta sola.")
        S("Gestionar las sesiones")
        P("Cada sesión se puede pausar, reactivar, pedir un código nuevo (es de un solo uso y caduca a los 10 minutos; quien lo use sustituye al ayudante anterior), revocar (el ayudante pierde el acceso para siempre) o borrar. El estado de la conexión solo se ve en esa pantalla.")

        H("Si eres el ayudante de otros magos")
        P("Con Magic Friends también puedes ser tú quien cambia en remoto los números de otros magos. En los ajustes, apartado «Magic Friends», pulsa «Soy el ayudante». La app solo usa internet al unirte, al salir de una conexión y mientras tienes una abierta.")
        S("Tu lista de conexiones")
        P("Es como la lista de sesiones del mago, pero al revés: cada vez que te unes a una sesión con su código, queda en tu lista, sea del mismo mago o de otro. Escribe el código de 6 caracteres (es de un solo uso) y tu nombre (lo verá el mago) y pulsa «Unirme». Cada tarjeta enseña el último estado que se supo: esperando a que el mago acepte, activa, pausada, caducada, o por qué ya no sirve (rechazada, borrada, revocada…).")
        S("Entrar en una conexión")
        P("Pulsa «Entrar» en la tarjeta: la app se conecta con ese mago y te enseña el estado de esa sesión (si el mago la tiene activa o no) y su plantilla, que es el plan guardado para esa conexión. Cada conexión tiene la suya, así que puedes pasar de una a otra sin perder nada. Al entrar, la lista se actualiza con lo que encuentres.")
        S("Preparar y enviar tu plan")
        P("Es el mismo editor de forzaje de los ajustes (modo, centésimas por vuelta, qué forzar al parar…). Lo que escribas no se manda solo:")
        P("• Con la sesión activa, pulsa «Enviar»: todo tu plan llega al móvil del mago, que pasa a usarlo en lugar de sus ajustes de forzaje. Puedes volver a enviar hasta justo antes de que el mago pulse Vuelta o Parar. «Soltar el control» quita tu plan y el móvil del mago vuelve a sus propios ajustes.")
        P("• Con la sesión pausada, pulsa «Guardar plantilla»: se guarda en esa conexión y el mago la usará cuando active la sesión, así que puedes dejarla preparada de antemano. «Vaciar plantilla» la borra.")
        P("• Con la sesión caducada, o sin conexión, no se puede guardar nada. Si eliges «Tiempo total» y el móvil del mago no enseña los totales, allí se fuerza el tiempo de vuelta.")
        S("Salir de una conexión")
        P("«Salir de la sesión» (dentro de la conexión) o «Salir» en la tarjeta: dejas de controlar esa sesión y se borra tu plantilla en ella, de modo que el móvil del mago vuelve a sus propios ajustes. La sesión sigue siendo del mago; solo desaparece de tu lista. Si el mago te revoca o borra la sesión, la tarjeta lo dice y la quitas con «Quitar».")

        H("Cómo abrir los ajustes")
        P("No hay ningún botón de ajustes. Mantén pulsado (1,5 segundos por defecto) en cualquier zona vacía de la pantalla, donde no haya botones. Deja el dedo quieto: si lo mueves, se cancela.")

        H("Los ajustes, uno a uno")
        S("Look and feel")
        P("Elige el aspecto del reloj: Samsung, iPhone, Pixel, OnePlus, OPPO, Xiaomi o Huawei. Todos funcionan igual por dentro. En Samsung y iPhone puedes deslizar para ver el reloj analógico.")
        S("Mostrar tiempos totales")
        P("Algunos diseños enseñan en cada vuelta el tiempo de vuelta y el tiempo total. Si desactivas esta opción, solo se ve el tiempo de vuelta. En el diseño del iPhone no hay columna de totales, así que no aplica.")
        S("Modo de forzaje")
        P("«Por vueltas» o «Cronómetro (al pulsar Parar)», como se explica arriba.")
        S("Forzar las centésimas en (modo por vueltas)")
        P("«Tiempo de vuelta» (lo normal): las centésimas que escribes aparecen en el tiempo de cada vuelta, y el total sale como consecuencia. «Tiempo total»: se fuerzan en el total de cada vuelta. Si los totales no se ven (diseño sin totales o totales ocultos), «Tiempo total» no está disponible y se usa «Tiempo de vuelta».")
        S("Qué forzar al parar (modo cronómetro)")
        P("«Solo centésimas del contador grande» o «Contador completo (minutos, segundos y centésimas)», y debajo los números que quieres. Es un único valor: no hay lista.")
        S("Pulsación larga para abrir los ajustes")
        P("Cuánto hay que mantener pulsado en una zona vacía para entrar en los ajustes. De 0,5 a 5 segundos.")
        S("Centésimas forzadas por vuelta")
        P("La lista de números del modo por vueltas. Vienen 4 por defecto; con «Añadir vuelta» agregas una más y con «Quitar» eliminas una.")
        S("Magic Friends")
        P("El interruptor «Usar Magic Friends» y, con él activado, el botón «Sesiones» (para que otra persona cambie tus ajustes), y debajo «Soy el ayudante» (tu lista de conexiones, para cambiar tú los ajustes de otros magos). Se explica en los apartados de Magic Friends. Si la app se compiló sin la configuración del servicio, el interruptor sale desactivado.")
        S("Icono de la aplicación")
        P("Despliega la lista de iconos (Samsung, iPhone, Pixel…) y elige el que quieras para el lanzador del móvil. Antes de cambiarlo te avisa y te pide confirmación. En Android la app se reinicia para aplicarlo; en iPhone, el sistema muestra su propio aviso.")
        S("Nombre de la aplicación")
        P("Solo en Android. Elige cómo se llama la app bajo el icono: Chronix, Reloj, Clock o Cronómetro. También pide confirmación y reinicia la app.")
        S("Guía de inicio")
        P("La guía que aparece al abrir la app. «Ocultar guía de inicio» la desactiva; «Ver guía» te la enseña de nuevo cuando quieras. Mientras esté activa, al entrar en los ajustes se te recomienda desactivarla.")

        H("Consejos")
        P("• Prepara los números antes del truco y comprueba el forzaje una vez.")
        P("• Si cierras la app, el forzaje armado se pierde: vuelve a armarlo con la pulsación larga en Restablecer.")
        P("• Si no vibra, comprueba que el móvil no esté en modo silencio con la vibración desactivada.")

        Spacer(Modifier.height(32.dp))
        Text(CREDITS, fontSize = 13.sp, color = Color(0xFF7A7A80), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun H(text: String) {
    Spacer(Modifier.height(24.dp))
    Text(text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF3F3FE0))
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun S(text: String) {
    Spacer(Modifier.height(10.dp))
    Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
}

@Composable
private fun P(text: String) {
    Text(text, fontSize = 15.sp, lineHeight = 22.sp, color = Color(0xFF222226), modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
}
