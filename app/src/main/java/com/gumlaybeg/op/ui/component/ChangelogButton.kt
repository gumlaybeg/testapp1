package com.gumlaybeg.op.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gumlaybeg.op.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangelogButton(
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }

    FilledTonalIconButton(
        onClick = { showSheet = true },
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(R.drawable.info),
            contentDescription = stringResource(R.string.Changelog),
        )
    }

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                ReleaseNotesCard()
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
